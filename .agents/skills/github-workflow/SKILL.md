---
name: github-workflow
description: Manages Git branching, Conventional Commits, Pull Request creation via GitHub CLI (gh), and GitHub Actions CI workflows. Use when creating branches, committing changes, opening or reviewing PRs, resolving merge conflicts, or configuring .github/workflows.
---

# GitHub & Git Workflow Standards

Follow these conventions whenever performing Git operations, creating Pull Requests, or editing GitHub Actions workflows:

## 1. Branch Naming
- Always branch off the latest `main` (or `develop` if present) before making changes.
- Use the format `<type>/<short-kebab-description>`:
  - `feat/` — new features or endpoints
  - `fix/` — bug fixes
  - `refactor/` — code restructuring without behavior change
  - `chore/` — dependency updates, build config, or CI changes
  - `docs/` — README or documentation updates

## 2. Commit Messages (Conventional Commits)
- Format: `<type>(<scope>): <imperative summary>` (e.g., `feat(orders): add paginated filtering endpoint`).
- Keep the subject line under 72 characters, lowercase, with no trailing period.
- Group logical changes into atomic commits; never commit `.env`, credentials, or local IDE files.

## 3. Pull Requests (via `gh` CLI)
- Before opening a PR, run the project's test suite (`./mvnw test` or `./gradlew test`) to confirm a clean build.
- Create PRs using `gh pr create` with:
  - **Summary:** 2–3 bullet points explaining *what* changed and *why*.
  - **Testing:** How the changes were verified (unit/integration tests, manual checks).
  - **Checklist:** Confirm no secrets, breaking API changes, or unmigrated schema changes exist.

## 4. GitHub Actions CI
- Place workflows in `.github/workflows/`.
- Pin action versions to major releases (e.g., `actions/checkout@v4`, `actions/setup-java@v4` with `distribution: 'temurin'` and `java-version: '21'`).
- Enable Maven/Gradle dependency caching (`cache: 'maven'` or `'gradle'`) to keep CI builds fast.

## Safety
- Never run `git push --force` on `main` or shared branches without explicit user confirmation.
- Never commit API keys, tokens, or `application-local.yml` secrets.