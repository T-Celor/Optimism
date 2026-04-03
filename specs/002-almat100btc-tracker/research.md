# Research: ALMAT100BTC Portfolio Tracker & Fund Management

**Date**: 2026-06-24 | **Branch**: `002-almat100btc-tracker`

## Resolved Technical Decisions

### Decision 1: Frontend Framework - Standalone React (UMD CDN format)

**Decision**: Use React 18 and ReactDOM loaded via UMD CDN, and execute code in the browser.

**Rationale**: Since the parent application is packaged as a standard Maven multi-module structure, adding a complex Node build system (Vite/Webpack) for a single page would greatly complicate local packaging, developer setup, and native GraalVM builds. Standalone React loaded from CDN keeps packaging simple and leverages the browser directly.

**Alternatives considered**:
- **Vanilla JS**: Rejected. Rendering complex lists, dynamic forms, and charts is highly boilerplate-heavy in vanilla JS. React provides clean component state management.
- **Vite/Webpack build setup**: Rejected. Introduces dependency on Node.js and a build pipeline, violating the simplicity and subatomic runtime principles of the repository.

---

### Decision 2: Data Persistence - AlmatFundTransaction (Quarkus Panache JPA)

**Decision**: Persist transactions using a standard JPA entity `AlmatFundTransaction` in H2.

**Rationale**: Fund transaction ledger requires ACID compliance and persistence to track Net Asset Value (NAV) reliably. Storing deposits/withdrawals in the H2 database through Hibernate Panache matches the existing data model architecture.

**Alternatives considered**:
- **Local Storage**: Rejected. Users expect their fund history to survive browser cache wipes and to sync across logins.
- **In-Memory Cache**: Rejected. Data would be lost on server restart.

---

### Decision 3: Asset Price Fetching & NAV Valuation Engine

**Decision**: Re-use existing `StockMetricsFetcher` and `ValuationApplicationService` ports.

**Rationale**: The system already fetches prices and derived metrics for `QQQSIM`, `TLTSIM`, `GLDSIM`, `BTCSIM` (via Yahoo/simulated loader). Re-using these interfaces maintains modular boundaries and adheres to Principle II (Three-Tier Fallback).

**Alternatives considered**:
- **Custom scrapers in the module**: Rejected. Violates modular domain boundaries (loaders/scrapers belong in infrastructure source adapters).

## No Remaining Unknowns

All design options have been reviewed and verified against codebase capabilities.
