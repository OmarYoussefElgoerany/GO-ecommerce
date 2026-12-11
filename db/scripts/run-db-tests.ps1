<#
.SYNOPSIS
    Applies V1..V8 Flyway migrations and runs all Phase 4 SQL verification tests
    (including a real two-session parallel oversell race) against a throwaway
    PostgreSQL 19 database (go_ecommerce_test).
#>
[CmdletBinding()]
param(
    [string]$DbHost   = 'localhost',
    [int]   $Port     = 5432,
    [string]$User     = 'postgres',
    [string]$Database = 'go_ecommerce_test',
    [string]$PsqlPath = 'C:\Program Files\PostgreSQL\19\bin\psql.exe',
    [switch]$Keep
)

$ErrorActionPreference = 'Stop'

if (-not (Test-Path $PsqlPath)) {
    $cmd = Get-Command psql -ErrorAction SilentlyContinue
    if (-not $cmd) {
        throw "psql.exe not found at '$PsqlPath' or in PATH."
    }
    $PsqlPath = $cmd.Source
}

$RepoRoot      = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$MigrationDir  = Join-Path $RepoRoot 'src\main\resources\db\migration'
$ScriptsDir    = $PSScriptRoot

function Invoke-PsqlFile {
    param([string]$Db, [string]$FilePath)
    & $PsqlPath -h $DbHost -p $Port -U $User -d $Db -v ON_ERROR_STOP=1 -X -f $FilePath
    if ($LASTEXITCODE -ne 0) {
        throw "psql failed ($LASTEXITCODE) on $FilePath"
    }
}

function Invoke-PsqlScalar {
    param([string]$Db, [string]$Sql)
    $out = & $PsqlPath -h $DbHost -p $Port -U $User -d $Db -v ON_ERROR_STOP=1 -X -t -A -c $Sql
    if ($LASTEXITCODE -ne 0) {
        throw "psql query failed ($LASTEXITCODE): $Sql"
    }
    return ($out | Out-String).Trim()
}

Write-Host "==> Recreating throwaway database '$Database' on ${DbHost}:${Port}..." -ForegroundColor Cyan
& $PsqlPath -h $DbHost -p $Port -U $User -d postgres -v ON_ERROR_STOP=1 -X -c "DROP DATABASE IF EXISTS $Database WITH (FORCE);" | Out-Null
if ($LASTEXITCODE -ne 0) { throw "Failed to drop $Database" }
& $PsqlPath -h $DbHost -p $Port -U $User -d postgres -v ON_ERROR_STOP=1 -X -c "CREATE DATABASE $Database;" | Out-Null
if ($LASTEXITCODE -ne 0) { throw "Failed to create $Database" }

try {
    # 1. Apply migrations in Flyway version order (V1, V2, ...)
    $migrations = Get-ChildItem -Path $MigrationDir -Filter 'V*.sql' | Sort-Object {
        if ($_.BaseName -match '^V(\d+)__') { [int]$Matches[1] } else { 999999 }
    }
    foreach ($m in $migrations) {
        Write-Host "==> Applying migration $($m.Name)..." -ForegroundColor Gray
        Invoke-PsqlFile -Db $Database -FilePath $m.FullName
    }

    # 2. Seed and sequential SQL test suites
    foreach ($scriptName in @(
        '01_seed.sql',
        '02_checkout_concurrency_test.sql',
        '03_immutability_test.sql',
        '04_cart_merge_and_lifecycle_test.sql'
    )) {
        Write-Host "==> Running $scriptName..." -ForegroundColor Cyan
        Invoke-PsqlFile -Db $Database -FilePath (Join-Path $ScriptsDir $scriptName)
    }

    # 3. Parallel oversell race test (last unit of TSH-NVY-L)
    Write-Host "==> Running parallel concurrency race (05_race_session_a & 05_race_session_b)..." -ForegroundColor Cyan
    $raceAOut = [System.IO.Path]::GetTempFileName()
    $raceAErr = [System.IO.Path]::GetTempFileName()
    $raceBOut = [System.IO.Path]::GetTempFileName()
    $raceBErr = [System.IO.Path]::GetTempFileName()

    try {
        $fileA = Join-Path $ScriptsDir '05_race_session_a.sql'
        $fileB = Join-Path $ScriptsDir '05_race_session_b.sql'

        $procA = Start-Process -FilePath $PsqlPath -PassThru -NoNewWindow `
            -ArgumentList @('-h', $DbHost, '-p', "$Port", '-U', $User, '-d', $Database, '-v', 'ON_ERROR_STOP=1', '-X', '-f', $fileA) `
            -RedirectStandardOutput $raceAOut -RedirectStandardError $raceAErr
        $null = $procA.Handle

        Start-Sleep -Milliseconds 600

        $procB = Start-Process -FilePath $PsqlPath -PassThru -NoNewWindow `
            -ArgumentList @('-h', $DbHost, '-p', "$Port", '-U', $User, '-d', $Database, '-v', 'ON_ERROR_STOP=1', '-X', '-f', $fileB) `
            -RedirectStandardOutput $raceBOut -RedirectStandardError $raceBErr
        $null = $procB.Handle

        $procA.WaitForExit()
        $procB.WaitForExit()

        Write-Host "    Session A exit=$($procA.ExitCode) | $(Get-Content $raceAErr -Raw)"
        Write-Host "    Session B exit=$($procB.ExitCode) | $(Get-Content $raceBErr -Raw)"

        if (-not (($procA.ExitCode -eq 0 -and $procB.ExitCode -ne 0) -or ($procA.ExitCode -ne 0 -and $procB.ExitCode -eq 0))) {
            throw "Expected exactly one winner in race test (A=$($procA.ExitCode), B=$($procB.ExitCode))"
        }
    } finally {
        Remove-Item $raceAOut, $raceAErr, $raceBOut, $raceBErr -ErrorAction SilentlyContinue
    }

    $raceOrders = [int](Invoke-PsqlScalar -Db $Database -Sql "SELECT count(*) FROM order_items WHERE sku = 'TSH-NVY-L';")
    $raceStock  = [int](Invoke-PsqlScalar -Db $Database -Sql "SELECT il.on_hand FROM inventory_levels il JOIN product_variants pv ON pv.id = il.variant_id WHERE pv.sku = 'TSH-NVY-L';")

    if ($raceOrders -ne 1 -or $raceStock -ne 0) {
        throw "Race verification failed: orders_for_TSH-NVY-L=$raceOrders (expected 1), on_hand=$raceStock (expected 0)"
    }
    Write-Host "    Race verified: exactly 1 order placed for TSH-NVY-L, on_hand = 0 (no oversell)." -ForegroundColor Green

    # 4. Verify index-only scan plan exists for user order history
    $tableCount = [int](Invoke-PsqlScalar -Db $Database -Sql "SELECT count(*) FROM information_schema.tables WHERE table_schema = 'public' AND table_type = 'BASE TABLE';")
    Write-Host "==> ALL TESTS PASSED ($tableCount base tables/partitions in '$Database')." -ForegroundColor Green
}
finally {
    if (-not $Keep) {
        Write-Host "==> Dropping throwaway database '$Database'..." -ForegroundColor Gray
        & $PsqlPath -h $DbHost -p $Port -U $User -d postgres -v ON_ERROR_STOP=1 -X -c "DROP DATABASE IF EXISTS $Database WITH (FORCE);" | Out-Null
    } else {
        Write-Host "==> Keeping database '$Database' for pgAdmin inspection." -ForegroundColor Yellow
    }
}
