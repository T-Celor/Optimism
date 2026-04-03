# Implementation Plan: Optimism Financial Analysis Platform

**Branch**: `001-financial-analysis-platform` | **Date**: 2026-06-24 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/001-financial-analysis-platform/spec.md`

## Summary

The Optimism platform is an existing financial analysis system providing stock screening, intrinsic value calculation, portfolio backtesting, Monte Carlo simulation, macro economic indicators, and pre-built investment strategies. The platform follows a Quarkus multi-module Maven architecture with a three-tier caching pattern (Caffeine → H2 → external API), JWT authentication, and ports/adapters domain separation. This plan documents the existing architecture and validates it against the specification and constitution.

## Technical Context

**Language/Version**: Java 25 (Maven compiler release 25)

**Primary Dependencies**: Quarkus 3.32.3, Hibernate ORM Panache, Caffeine cache, SmallRye JWT, SmallRye Mutiny (reactive), MicroProfile REST Client, Jsoup (HTML scraping), RestAssured (testing)

**Storage**: H2 file-based database (`./data/optimism.mv.db`), Hibernate auto-migration (`update` mode)

**Testing**: JUnit 5 via `quarkus-junit5`, RestAssured for REST endpoint testing, `@QuarkusTest` integration tests. Integration tests skipped by default (`<skipITs>true</skipITs>`).

**Target Platform**: JVM server (port 8080), GraalVM native build supported

**Project Type**: Multi-module Maven web service with SPA frontend (static files)

**Performance Goals**: Valuation <10s (cache hit), <30s (cache miss); Backtest <15s for 10-year period; Monte Carlo <60s for 5000 simulations; Strategy evaluation <30s

**Constraints**: Single H2 file DB (no clustering); external API rate limits handled by fallback; Yahoo Finance auth via cookie+crumb (20-min refresh); additive-only API versioning; 365-day snapshot retention

**Scale/Scope**: Single-user/small-team; 416 tickers; 8 investment strategies; 3 macro indicators

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Gate | Status | Evidence |
|------|--------|----------|
| I. Quarkus-First | PASS | Quarkus 3.32.3 with reactive routes, Panache ORM, dev mode live reload |
| II. Three-Tier Fallback | PASS | MyCache (Caffeine) → DailyCache (H2) → external API (auto-save). Documented in FR-003, SC-007 |
| III. Modular Domain Boundaries | PASS | 10 Maven modules with clear domain separation: Core, User, Screener, Indicators, Strategies, Backtest, Yahoo, Fred, Valuation, Investing |
| IV. Secure Authenticated API | PASS | JWT auth via SPAFilter, BCrypt passwords, per-user data isolation (FR-001, FR-012) |
| V. Graceful Degradation | PASS | Three-tier fallback ensures cached data served when APIs down (SC-007), constitution Principle V |

**All gates pass. No violations.**

## Project Structure

### Documentation (this feature)

```text
specs/001-financial-analysis-platform/
├── spec.md              # Feature specification (clarified 2026-06-24)
├── plan.md              # This file
├── research.md          # Phase 0 output
├── data-model.md        # Phase 1 output
├── quickstart.md        # Phase 1 output
├── contracts/           # Phase 1 output (API contracts)
│   └── api.md           # JSON API contracts for all endpoints
└── tasks.md             # Phase 2 output (/speckit-tasks command)
```

### Source Code (repository root)

```text
Optimism/                          # Maven multi-module monorepo
├── pom.xml                        # Parent POM (module list, dependency management)
├── OptimismCore/                  # App entrypoint (CoreStartup, SPAFilter, application.properties)
│   └── src/main/java/com/optimism/core/
├── OptimismUser/                  # Auth, favorites, watchlists, portfolio (JPA entities)
│   └── src/main/java/com/optimism/user/
├── OptimismScreener/              # Stock screener, ticker loading, daily cache
│   └── src/main/java/com/optimism/screener/
├── OptimismValuation/             # Valuation calculator, scoring service
│   └── src/main/java/com/optimism/valuation/
├── OptimismYahoo/                 # Yahoo Finance client, stock data ports
│   └── src/main/java/com/optimism/yahoo/
├── OptimismFred/                  # FRED economic data fetcher
│   └── src/main/java/com/optimism/fred/
├── OptimismInvesting/             # Investing.com bond yield scraping
│   └── src/main/java/com/optimism/valuation/ (InvestingResource)
├── OptimismIndicators/            # Quadrant, three-yield, ratio indicators
│   └── src/main/java/com/optimism/indicators/
├── OptimismStrategies/            # Investment strategy backtests
│   └── src/main/java/com/optimism/strategies/
├── OptimismBacktest/              # Portfolio backtesting, Monte Carlo
│   └── src/main/java/com/optimism/backtest/
└── OptimismGuru/                  # EXCLUDED (commented out in root pom.xml)
```

**Structure Decision**: Maven multi-module with ports/adapters pattern per module. Each module follows `domain/port` (interfaces) → `infrastructure/adapter` (implementations) → `infrastructure/rest` (REST resources). OptimismCore is the sole runnable module; all others are libraries auto-discovered via `quarkus.index-dependency`.

## Complexity Tracking

No constitution violations. No complexity justification needed.
