# Research: Optimism Financial Analysis Platform

**Date**: 2026-06-24 | **Branch**: `001-financial-analysis-platform`

## Resolved Technical Decisions

All technical decisions are already implemented in the codebase. This document records the decisions and their rationale for reference.

### Decision 1: Framework — Quarkus 3.32.3

**Decision**: Use Quarkus as the application framework.

**Rationale**: Fast startup, live reload in dev mode, built-in Hibernate ORM Panache, MicroProfile REST Client, SmallRye JWT, reactive routes via Vert.x. Enables both JVM and GraalVM native builds.

**Alternatives considered**: Spring Boot (heavier startup), Micronaut (less mature ecosystem).

**Source**: `pom.xml` — `quarkus.platform.version=3.32.3`

---

### Decision 2: Database — H2 File-Based

**Decision**: Use H2 as a file-based database with Hibernate auto-migration.

**Rationale**: Zero-infrastructure setup for a single-user/small-team tool. File persistence at `./data/optimism.mv.db` survives restarts. `hibernate-orm.database.generation=update` handles schema evolution automatically.

**Alternatives considered**: PostgreSQL (requires separate installation), SQLite (less JPA support), in-memory H2 (data lost on restart).

**Source**: `OptimismCore/src/main/resources/application.properties`

---

### Decision 3: Caching — Three-Tier (Caffeine → H2 → API)

**Decision**: All data lookups follow: in-memory Caffeine cache (2h TTL) → H2 `daily_cache` table → external API (auto-save result).

**Rationale**: Minimizes external API calls (rate limits, latency), ensures graceful degradation when APIs are unavailable, and provides fast startup via daily snapshot loading.

**Alternatives considered**: Redis (adds infrastructure), single-tier cache (insufficient for rate limits), no cache (too many API calls).

**Source**: Constitution Principle II, `MyCache.java`, `TickerLoader.java`

---

### Decision 4: Authentication — JWT via SmallRye

**Decision**: JWT-based authentication with tokens issued on login (2h expiry), delivered via `Authorization: Bearer` header or `jwt` httpOnly cookie.

**Rationale**: Stateless authentication suitable for SPA architecture. Cookie fallback enables browser-based SPA to work without explicit token management. BCrypt password hashing via Quarkus JPA Security.

**Alternatives considered**: Session-based auth (requires server-side state), OAuth2 (overkill for single-team tool).

**Source**: `SPAFilter.java`, `AuthResource.java`, `application.properties` (`mp.jwt.verify.issuer`, `smallrye.jwt.sign.key-location`)

---

### Decision 5: External Data Sources

**Decision**: Yahoo Finance (REST client with cookie+crumb auth), FRED (CSV fetch with retry), Investing.com (Jsoup scraping).

**Rationale**: Yahoo provides comprehensive stock financial data. FRED provides free macro economic time series. Investing.com provides sovereign bond yields needed for CAPM risk-free rate.

**Alternatives considered**: Bloomberg API (expensive), Alpha Vantage (rate-limited), Quandl (deprecated).

**Source**: `YahooFinanceClient.java`, `FredSeriesService.java`, `InvestingBondYieldAdapter.java`

---

### Decision 6: Reactive vs Imperative

**Decision**: Mixed approach — Yahoo Finance client uses Mutiny `Uni` (reactive), most business logic is imperative.

**Rationale**: Yahoo Finance calls benefit from non-blocking I/O (multiple concurrent ticker fetches). Business logic (scoring, backtesting) is CPU-bound and doesn't benefit from reactive patterns.

**Source**: `StockDataSource.java` returns `Uni<StockData>`, `BacktestSimulator.java` is synchronous.

---

### Decision 7: Module Architecture — Ports & Adapters

**Decision**: Each module follows `domain/port` (interfaces) → `infrastructure/adapter` (implementations) → `infrastructure/rest` (REST resources).

**Rationale**: Clean separation of domain logic from infrastructure. Enables testing with mock adapters. Follows hexagonal architecture principles.

**Source**: `StockMetricsFetcher.java` (port), `ValuationDataMetricsFetcher.java` (adapter), `StockResource.java` (REST).

---

### Decision 8: Ticker Loading Strategy

**Decision**: Load 416 tickers from a static text file at startup (async) and daily at 01:00. Use `tickers-test` (1 ticker) for fast test runs.

**Rationale**: Ticker universe is relatively static. Startup loading ensures data is available immediately. Daily refresh keeps data current. Test file enables fast CI/local verification.

**Source**: `TickerLoader.java`, `tickers`, `tickers-test`

---

### Decision 9: Native Build Configuration

**Decision**: GraalVM native build with specific `--initialize-at-build-time` and `--initialize-at-run-time` flags for JDK HTTP internals and Guru rotator classes.

**Rationale**: GraalVM native compilation requires explicit initialization control for classes that use reflection or dynamic class loading.

**Source**: `application.properties` — `quarkus.native.additional-build-args`

---

### Decision 10: OptimismGuru Disabled

**Decision**: OptimismGuru module is commented out in root `pom.xml` and dependency declarations.

**Rationale**: GuruFocus scraping with Jsoup + user-agent rotation is fragile and may violate terms of service. The screener now uses other data sources.

**Source**: Root `pom.xml` line 12, `OptimismScreener/pom.xml` lines 21-24, `OptimismValuation/pom.xml` lines 63-66

## No Remaining Unknowns

All NEEDS CLARIFICATION items resolved by codebase analysis. No external research required.
