# AGENTS.md — Optimism

## What this is

Java 25 / Quarkus 3.32.3 monorepo (Maven multi-module) for financial analysis: stock screening, valuation, backtesting, macro indicators, and investment strategies. H2 file-based DB, Caffeine in-memory cache, JWT auth.

## Build & run

```bash
./mvnw quarkus:dev          # dev mode with live reload (port 8080)
./mvnw clean test            # build + unit tests (integration tests skipped by default)
./mvnw clean compile         # compile only
./mvnw package               # produces quarkus-app/ (not uber-jar)
./mvnw package -Dquarkus.package.jar-type=uber-jar   # uber-jar
./mvnw package -Dnative      # GraalVM native build
```

**Windows**: use `mvnw.cmd` instead of `./mvnw`.

Integration tests are skipped (`<skipITs>true</skipITs>` in root pom). To run them: `./mvnw verify -DskipITs=false`.

## Module architecture

OptimismCore is the **only runnable module**. It has `CoreStartup.java` that makes Quarkus treat it as the app (not a library). All other modules are libraries whose REST resources get auto-discovered by Quarkus at runtime.

**Dependency graph (simplified):**
```
OptimismCore (app entrypoint)
├── OptimismUser        (auth, favorites, watchlists — JPA entities)
├── OptimismScreener    (stock screener, ticker loading, daily cache)
│   ├── OptimismUser
│   └── OptimismValuation
│       ├── OptimismFred
│       ├── OptimismYahoo
│       └── OptimismInvesting
│           └── OptimismFred
├── OptimismIndicators  (quadrant, three-yield, ratio indicators)
│   ├── OptimismFred
│   └── OptimismYahoo
├── OptimismStrategies  (investment strategy backtests)
│   ├── OptimismBacktest
│   ├── OptimismIndicators
│   ├── OptimismFred
│   └── OptimismYahoo
├── OptimismYahoo       (Yahoo Finance client, stock data ports)
│   └── OptimismFred
└── OptimismBacktest    (portfolio backtesting, Monte Carlo)
    ├── OptimismYahoo
    ├── OptimismIndicators
    └── OptimismFred

OptimismFred            (FRED economic data fetcher, low-level data adapter)
OptimismGuru            (EXCLUDED — commented out in root pom.xml, do not enable)
```

**Key ports/adapters pattern**: Each module follows `domain/port` (interfaces) → `infrastructure/adapter` (implementations) → `infrastructure/rest` (REST resources).

## Critical config & gotchas

**H2 database** writes to `./data/optimism.mv.db` (relative to working dir). On startup with `quarkus.hibernate-orm.database.generation=update`, schema auto-migrates.

**Ticker loading**: `TickerLoader` runs at startup and daily at 01:00. Reads `app.ticker.file` (default: `src/main/resources/tickers`, ~416 tickers). Use `tickers-test` (1 ticker: WEC) for fast tests via `app.ticker.file=src/main/resources/tickers-test`. Set `app.ticker.enabled=false` to skip loading entirely. **Note**: the `tickers` file has a prose header on line 1 — the parser skips it (lines that are empty or start with `#` are ignored, but the first line is actually just text, not a ticker).

**Three-tier fallback** (constitution rule): all data lookups follow: in-memory cache (Caffeine, 2h TTL) → H2 `daily_cache` table → external API (auto-saves result).

**JWT auth**: Uses `smallrye-jwt`. Key expected at `privateKey.pem` in resources. Issuer: `https://optimism.com`. Public paths: `/login`, `/api/auth/login`, `/api/auth/register`. All other paths require JWT with `USER` group. Tokens accepted via `Authorization: Bearer <token>` header or `jwt` cookie.

**Quarkus index-dependencies**: OptimismCore's `application.properties` declares `quarkus.index-dependency.*` for every sub-module. If you add a new module, add its index-dependency entry there or Quarkus won't discover its CDI beans.

**Jandex plugin**: OptimismFred and OptimismScreener use `jandex-maven-plugin` to build a class index. If you add CDI beans to a library module and they aren't discovered, you may need to add this plugin to that module's pom.

**Native build**: Configured with specific `--initialize-at-build-time` and `--initialize-at-run-time` flags for JDK HTTP internals and Guru rotator classes in `OptimismCore/src/main/resources/application.properties`. If native build breaks after adding classes, check these flags.

**OptimismGuru is disabled**: Commented out in root `pom.xml` and in OptimismScreener/Valuation pom dependencies. It scrapes GuruFocus with Jsoup + user-agent rotation. Do not re-enable without checking the rotator classes still work with current Quarkus.

## Testing

Tests are `@QuarkusTest` using RestAssured. Few tests exist — most modules have none. E2E tests in OptimismValuation and OptimismInvesting hit live Yahoo Finance API (require network + valid Yahoo auth via `YahooAuthService`).

```bash
./mvnw test -pl OptimismValuation    # run tests in one module only
./mvnw test -pl OptimismBacktest     # run backtest tests only
```

## Docker

Dockerfiles in `OptimismCore/src/main/docker/` (JVM, native, native-micro). Container image build via Jib is configured in OptimismBacktest test properties.

## Spec Kit

A `.specify/` directory exists with Spec Kit configuration (constitution, templates, workflows). The constitution at `.specify/memory/constitution.md` documents core architectural principles — read it before making structural changes.
