# Optimism Constitution

## Core Principles

### I. Supersonic Subatomic Java (Quarkus-First)
Optimism is built on Quarkus 3.32.x and Java 25. Utilize reactive features where appropriate, enforce fast startup, and leverage Quarkus dev mode and live reloading for active development.

### II. Three-Tier Fallback Storage Pattern
All data operations (specifically financial and stock ticker lookups) must strictly adhere to the cache hierarchy:
1. Check in-memory cache (Caffeine cache in `MyCache.java`).
2. Query the persistent H2 database for today's snapshot (`daily_cache` table).
3. Query external APIs (e.g., GuruFocus, Yahoo, Investing, FRED) as a final fallback, and auto-save the result back to both the database and cache.

### III. Modular Domain Boundaries
Enforce the Maven multi-module architecture. Code must live in the appropriate module:
* `OptimismCore` for common utils and shared models.
* `OptimismIndicators` and `OptimismStrategies` for analytical algorithms and backtesting logic.
* Scrapers/loaders in their respective source modules (`OptimismFred`, `OptimismYahoo`, `OptimismInvesting`, `OptimismGuru`).
* User profiles and session management in `OptimismUser`.

### IV. Secure and Authenticated API Operations
All REST endpoint definitions must prioritize identity verification. Secure database-altering actions and user favorites with proper authentication, ensuring favorites are scoped strictly per-user and passwords are encrypted using BCrypt.

### V. Graceful Degradation & Observability
If external stock/economic data sources are down or throttle requests, the application must gracefully degrade (e.g., serve cached data or historical snapshots) rather than crash. Maintain comprehensive and structured logging using Quarkus logging mechanisms.

## Technology Stack Constraints
* **Language/SDK:** Java 25 (Maven compiler release `25`).
* **Framework:** Quarkus 3.32.3+ (using `quarkus-bom`).
* **Database:** JDBC H2 file-based database (`./data/guruterminal`).
* **ORM:** Hibernate ORM with active record / Panache or standard JPA mapping where specified.

## Verification & Testing Workflow
* **Local Verification:** Always run `./mvnw clean test` or `./mvnw compile` to ensure all Maven modules build cleanly.
* **Development Flow:** Run `./mvnw quarkus:dev` in dev mode for interactive manual verification and endpoints testing.
* **Database Audits:** Verify cache saves and user favorites updates using test curl commands or integration tests.

## Governance
* This constitution governs all code generation and AI tasks in this project.
* Any changes to core storage behaviors or schema definitions require updating this constitution.

**Version**: 1.0.0 | **Ratified**: 2026-06-03 | **Last Amended**: 2026-06-03
