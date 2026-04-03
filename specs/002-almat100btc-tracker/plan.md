# Implementation Plan: ALMAT100BTC Portfolio Tracker & Fund Management

**Branch**: `002-almat100btc-tracker` | **Date**: 2026-06-24 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/002-almat100btc-tracker/spec.md`

## Summary

This feature implements a dedicated tracking and management module for the ALMAT100BTC investment strategy. It introduces:
1. A backend ledger system using a JPA entity `AlmatFundTransaction` to log capital deposits and withdrawals, calculate outstanding fund shares, and track Net Asset Value (NAV) per share.
2. REST endpoints `/api/almat-fund/*` to manage transactions, pull real-time assets summary, and retrieve historical NAV performance series.
3. A React dashboard in the frontend loading React, ReactDOM, and Babel standalone via CDNs to support a zero-build, responsive UI tracking the fund value, target allocations, and transaction history.

## Technical Context

**Language/Version**: Java 25 (Maven multi-module) and HTML5/Javascript (React UMD CDN format)

**Primary Dependencies**: Quarkus 3.32.3, Hibernate ORM Panache, Caffeine cache, SmallRye JWT, Chart.js (CDN), React 18 / ReactDOM (CDNs), Babel Standalone (CDN)

**Storage**: JDBC H2 file-based database (`./data/optimism.mv.db`), Hibernate auto-migration (`update` mode)

**Testing**: JUnit 5 via `@QuarkusTest`, RestAssured for REST endpoint tests.

**Target Platform**: JVM server (port 8080) and modern desktop web browsers

**Project Type**: Multi-module Maven application with embedded browser SPA

**Performance Goals**: Dashboard metrics fetch <2s; transaction postings <500ms; simulation runs <5s

**Constraints**: Single-user isolation per authentication; dynamic asset weights calculated on cached/fallback market prices; transactions validated against available balance

**Scale/Scope**: Track a single fund strategy (ALMAT100BTC) with historical transaction counts up to 10k items

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Gate | Status | Evidence |
|------|--------|----------|
| I. Quarkus-First | PASS | Build runs on Quarkus 3.32.3 multi-module layout, Java 25. |
| II. Three-Tier Fallback | PASS | Core prices are fetched from existing YahooFinanceClient/MyCache/DailyCache adapters. |
| III. Modular Domain Boundaries | PASS | Backend files are separated into existing modules (`OptimismUser`, `OptimismCore`, `OptimismStrategies`). |
| IV. Secure Authenticated API | PASS | Endpoints protected with standard JWT filter and password checks. |
| V. Graceful Degradation | PASS | Stale prices are handled via cache/database snapshot fallbacks; system logs errors without throwing exceptions. |

**All gates pass. No violations.**

## Project Structure

### Documentation (this feature)

```text
specs/002-almat100btc-tracker/
├── spec.md              # Feature specification (completed 2026-06-24)
├── plan.md              # This file
├── research.md          # Phase 0 output
├── data-model.md        # Phase 1 output
├── quickstart.md        # Phase 1 output
├── contracts/           # Phase 1 output (API contracts)
│   └── api.md           # API endpoints contracts
└── checklists/
    └── requirements.md  # Spec checklist (completed 2026-06-24)
```

### Source Code (repository root)

```text
Optimism/
├── pom.xml
├── OptimismCore/
│   └── src/main/resources/META-INF/resources/
│       ├── app/
│       │   ├── router.js                 # Route mapping update
│       │   └── modules/
│       │       └── almat100btc.jsx       # [NEW] React dashboard code
│       └── app/almat100btc.html          # [NEW] React application host
├── OptimismUser/
│   └── src/main/java/com/optimism/user/
│       ├── entity/
│       │   └── AlmatFundTransaction.java # [NEW] Persisted transaction entity
│       ├── resource/
│       │   └── AlmatFundResource.java    # [NEW] REST API controller
│       └── domain/service/
│           └── AlmatFundService.java     # [NEW] Fund and NAV calculation engine
```

**Structure Decision**: Add backend code within the existing `OptimismUser` module (models, service, resource) to leverage user authentication. Add the frontend React codebase inside `OptimismCore` resources as static HTML and UMD modules, linking it through the main Router.

## Complexity Tracking

No constitution violations. No complexity justification needed.
