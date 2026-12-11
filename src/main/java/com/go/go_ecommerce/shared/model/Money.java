package com.go.go_ecommerce.shared.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Monetary utilities matching the PostgreSQL schema's minor-unit representation:
 * all monetary {@code BIGINT} columns store exact integer piasters ({@code 1 EGP = 100 pt}, VAT-inclusive),
 * tax rates use {@code NUMERIC(7,6)}, and percentage promotions use integer basis points ({@code 1000 = 10.00%}).
 */
public final class Money {

    public static final String DEFAULT_CURRENCY = "EGP";
    public static final int MINOR_UNITS_SCALE = 2;
    private static final BigDecimal BASIS_POINTS_DIVISOR = BigDecimal.valueOf(10_000L);

    private Money() {}

    /**
     * Converts integer piasters (e.g. {@code 45000L}) to major-unit EGP with scale 2 ({@code 450.00}).
     */
    public static BigDecimal toMajorUnits(Long piasters) {
        return piasters == null ? null : BigDecimal.valueOf(piasters, MINOR_UNITS_SCALE);
    }

    /**
     * Converts a major-unit EGP decimal (up to 2 fractional digits) to exact integer piasters.
     *
     * @throws ArithmeticException if {@code majorUnits} contains sub-piaster precision
     */
    public static Long fromMajorUnits(BigDecimal majorUnits) {
        return majorUnits == null ? null : majorUnits.movePointRight(MINOR_UNITS_SCALE).longValueExact();
    }

    /**
     * Extracts VAT included in a gross piaster amount using PostgreSQL's {@code ck_order_items_vat} formula:
     * {@code round(gross * rate / (1 + rate))}.
     */
    public static long extractVatInclusiveTax(long grossPiasters, BigDecimal taxRate) {
        Objects.requireNonNull(taxRate, "taxRate must not be null");
        if (grossPiasters < 0) {
            throw new IllegalArgumentException("grossPiasters must not be negative");
        }
        if (taxRate.compareTo(BigDecimal.ZERO) < 0 || taxRate.compareTo(BigDecimal.ONE) >= 0) {
            throw new IllegalArgumentException("taxRate must be in [0, 1)");
        }
        if (grossPiasters == 0 || taxRate.signum() == 0) {
            return 0L;
        }
        BigDecimal gross = BigDecimal.valueOf(grossPiasters);
        BigDecimal numerator = gross.multiply(taxRate);
        BigDecimal divisor = BigDecimal.ONE.add(taxRate);
        return numerator.divide(divisor, 0, RoundingMode.HALF_UP).longValueExact();
    }

    /**
     * Computes a percentage amount in piasters from integer basis points ({@code 1000 = 10.00%}).
     */
    public static long applyBasisPoints(long basePiasters, long basisPoints) {
        if (basePiasters < 0 || basisPoints < 0) {
            throw new IllegalArgumentException("basePiasters and basisPoints must be non-negative");
        }
        if (basePiasters == 0 || basisPoints == 0) {
            return 0L;
        }
        return BigDecimal.valueOf(basePiasters)
                .multiply(BigDecimal.valueOf(basisPoints))
                .divide(BASIS_POINTS_DIVISOR, 0, RoundingMode.HALF_UP)
                .longValueExact();
    }
}
