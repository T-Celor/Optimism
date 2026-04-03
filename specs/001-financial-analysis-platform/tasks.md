# Tasks: Optimism Financial Analysis Platform

**Input**: Design documents from `/specs/001-financial-analysis-platform/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/api.md, quickstart.md

**Organization**: Tasks are grouped by user story to enable independent implementation and testing of each story.

**Note**: This platform already exists as a working codebase. Tasks focus on validating, documenting, and completing gaps in the existing implementation per the clarified specification.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies)
- **[Story]**: Which user story this task belongs to (e.g., US1, US2, US3)
- Include exact file paths in descriptions

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Project validation, documentation baseline, and cross-cutting infrastructure

- [ ] T001 Verify Maven multi-module build compiles cleanly with `mvnw.cmd clean compile` at the repository root
- [ ] T002 Run existing unit tests with `mvnw.cmd test` and document results at the repository root
- [ ] T003 Verify H2 database initialization at `./data/optimism.mv.db` with schema auto-migration as configured in `OptimismCore/src/main/resources/application.properties`
- [ ] T004 Validate `application.properties` configuration across all modules (Core, User, Screener, etc.)
- [ ] T005 [P] Verify JWT authentication setup — `privateKey.pem` exists at `OptimismCore/src/main/resources/privateKey.pem`, issuer configured, public paths set in `OptimismCore/src/main/resources/application.properties`
- [ ] T006 [P] Verify ticker loading — `tickers` file (416 symbols) at `OptimismCore/src/main/resources/tickers` and `tickers-test` (1 symbol) at `OptimismCore/src/main/resources/tickers-test` parse correctly
- [ ] T007 [P] Verify Caffeine cache configuration — 2h TTL, eviction policy, integration with `OptimismScreener/src/main/java/com/optimism/screener/domain/cache/MyCache.java`
- [ ] T008 Document module dependency graph in the root `pom.xml`
- [ ] T009 [P] Verify `quarkus.index-dependency` entries in `OptimismCore/src/main/resources/application.properties` for all library modules
- [ ] T010 [P] Verify native build flags in `OptimismCore/src/main/resources/application.properties` (`--initialize-at-build-time`, `--initialize-at-run-time`)

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Core infrastructure that MUST be complete before ANY user story can be implemented

**⚠️ CRITICAL**: No user story work can begin until this phase is complete

- [ ] T011 Validate three-tier fallback pattern (Caffeine → H2 daily_cache → external API) works end-to-end in `OptimismScreener/src/main/java/com/optimism/screener/domain/service/ScreenerService.java`
- [ ] T012 [P] Validate structured logging output for data fetch operations, cache hits/misses, and auth events in `OptimismScreener/src/main/java/com/optimism/screener/domain/service/TickerLoader.java` (FR-017)
- [ ] T013 [P] Validate JSON response format for all REST endpoints in `OptimismScreener/src/main/java/com/optimism/screener/infrastructure/resource/StockResource.java` (FR-018)
- [ ] T014 [P] Validate concurrent read access to shared data without locking in `OptimismScreener/src/main/java/com/optimism/screener/domain/service/ScreenerService.java` (FR-019)
- [ ] T015 Validate graceful degradation when external APIs are unavailable in `OptimismScreener/src/main/java/com/optimism/screener/domain/service/ScreenerService.java` (FR-003, SC-007)
- [ ] T016 Verify SPA routing serves `index.html` for client-side routes via `OptimismCore/src/main/java/com/optimism/core/SPAFilter.java` (FR-014)
- [ ] T017 [P] Verify per-user data isolation — users cannot access other users' favorites/watchlists/portfolios in `OptimismUser/src/main/java/com/optimism/user/resource/FavoriteResource.java` (FR-012)
- [ ] T018 Document error response format across all endpoints in `specs/001-financial-analysis-platform/contracts/api.md`
- [ ] T019 [P] Verify data retention policy — daily snapshots older than 365 days are purged from `OptimismScreener/src/main/java/com/optimism/screener/domain/cache/DailyCache.java` (FR-020)

**Checkpoint**: Foundation ready — user story implementation can now begin in parallel

---

## Phase 3: User Story 1 — Stock Screening and Valuation (Priority: P1) 🎯 MVP

**Goal**: An investor screens 416 tickers, views valuations with 7 sub-scores, intrinsic value, and status classification. System fetches from Yahoo Finance, calculates metrics, and persists daily snapshots.

**Independent Test**: Login, request valuation for AAPL, verify response includes inputs, derived metrics (ROIC, WACC, EVA Yield), 7 sub-scores, final score, status, and calculated intrinsic price.

### Implementation for User Story 1

- [x] T020 [P] [US1] Verify TickerLoader reads 416 tickers from `OptimismCore/src/main/resources/tickers` at startup in `OptimismScreener/src/main/java/com/optimism/screener/domain/service/TickerLoader.java`
- [x] T021 [P] [US1] Verify TickerLoader runs daily at 01:00 via scheduled execution in `OptimismScreener/src/main/java/com/optimism/screener/domain/service/TickerLoader.java`
- [x] T022 [P] [US1] Validate Yahoo Finance client authentication (cookie+crumb, 20-min refresh) in `OptimismYahoo/src/main/java/com/optimism/yahoo/infrastructure/adapter/yahoo/YahooFinanceClient.java`
- [x] T023 [P] [US1] Validate bond yield fetching from Investing.com in `OptimismInvesting/src/main/java/com/optimism/valuation/infrastructure/adapter/InvestingBondYieldAdapter.java`
- [x] T024 [US1] Verify `StockMetricsFetcher` port (`OptimismScreener/src/main/java/com/optimism/screener/domain/port/StockMetricsFetcher.java`) → `ValuationDataMetricsFetcher` adapter (`OptimismScreener/src/main/java/com/optimism/screener/infrastructure/adapter/ValuationDataMetricsFetcher.java`) chain
- [x] T025 [US1] Validate valuation calculation — hybrid of 4 methods (earnings/P-E 35%, FCF 35%, book value 15%, EV/EBITDA 15%) clamped to 40%-300% of market price in `OptimismValuation/src/main/java/com/optimism/valuation/domain/service/ValuationCalculator.java` (FR-004)
- [x] T026 [US1] Validate 7-dimension scoring — Quality, Value, Growth, Momentum, Profitability, Financial Strength, Moat on 0-10 scale in `OptimismValuation/src/main/java/com/optimism/valuation/domain/service/ScoringService.java` (FR-005)
- [x] T027 [US1] Validate stock classification — QUALITY_COMPOUNDER, VALUE_BUY, HIGH_GROWTH, SPECULATIVE, DESTROYING_VALUE, UNKNOWN in `OptimismScreener/src/main/java/com/optimism/screener/domain/entity/StockMetrics.java` (FR-006)
- [x] T028 [US1] Verify `GET /valuation/{symbol}` endpoint returns full response per `specs/001-financial-analysis-platform/contracts/api.md` in `OptimismValuation/src/main/java/com/optimism/valuation/infrastructure/rest/ValuationResource.java`
- [x] T029 [US1] Verify `GET /api/stocks?symbols=X,Y` returns StockMetrics array in `OptimismScreener/src/main/java/com/optimism/screener/infrastructure/resource/StockResource.java`
- [x] T030 [US1] Verify `GET /api/stocks/cached` returns all cached stocks without DB/API hit in `OptimismScreener/src/main/java/com/optimism/screener/infrastructure/resource/StockResource.java`
- [x] T031 [US1] Verify `GET /api/stocks/db/{date}` returns historical snapshot in `OptimismScreener/src/main/java/com/optimism/screener/infrastructure/resource/StockResource.java`
- [x] T032 [US1] Verify `POST /api/stocks/reload/{symbol}` evicts cache and re-fetches in `OptimismScreener/src/main/java/com/optimism/screener/infrastructure/resource/StockResource.java`
- [x] T033 [US1] Validate DailyCache persistence — keyed by (cache_date, symbol), unique constraint in `OptimismScreener/src/main/java/com/optimism/screener/domain/cache/DailyCache.java`
- [x] T034 [US1] Verify performance — valuation <10s cache hit, <30s cache miss in `OptimismValuation/src/test/java/com/optimism/valuation/infrastructure/rest/ValuationResourceE2ETest.java` (SC-001)
- [x] T035 [US1] Verify startup loading completes within 30 minutes first run, <1 minute subsequent in `OptimismScreener/src/main/java/com/optimism/screener/domain/service/TickerLoader.java` (SC-002)
- [x] T036 [US1] Validate edge case — invalid ticker returns error with appropriate messaging in `OptimismValuation/src/main/java/com/optimism/valuation/infrastructure/rest/ValuationResource.java`
- [ ] T037 [US1] Validate edge case — ticker file prose header on line 1 is skipped by parser in `OptimismScreener/src/main/java/com/optimism/screener/domain/service/TickerLoader.java`

**Checkpoint**: Stock screening and valuation fully functional and independently testable

---

## Phase 4: User Story 2 — Portfolio Backtesting (Priority: P1) 🎯 MVP

**Goal**: An investor creates custom portfolios, runs historical backtests with daily rebalancing and transaction costs, and runs Monte Carlo simulations for probabilistic outcomes.

**Independent Test**: Create portfolio (60% QQQ, 40% TLT), backtest 2020-2025, verify portfolio values, benchmark, metrics (CAGR, volatility, drawdown, Sharpe). Run Monte Carlo with 5000 simulations, verify P5/P50/P95 distributions.

### Implementation for User Story 2

- [x] T038 [P] [US2] Verify CustomPortfolio entity — userId, name, assets with weights in `OptimismBacktest/src/main/java/com/optimism/backtest/domain/model/CustomPortfolio.java` (data-model.md)
- [x] T039 [P] [US2] Verify PortfolioAsset entity — assetId, weight (BigDecimal), displayName in `OptimismBacktest/src/main/java/com/optimism/backtest/domain/model/PortfolioAsset.java`
- [x] T040 [P] [US2] Verify BacktestResult entity — cagr, volatility, maxDrawdown, timelineJson in `OptimismBacktest/src/main/java/com/optimism/backtest/domain/model/BacktestResult.java`
- [x] T041 [US2] Validate portfolio weight validation — weights must sum to 1.0 in `OptimismBacktest/src/main/java/com/optimism/backtest/domain/service/BacktestApplicationService.java` (FR-007, SC-010)
- [x] T042 [US2] Verify `POST /api/backtest` creates portfolio and returns ID per `specs/001-financial-analysis-platform/contracts/api.md` in `OptimismBacktest/src/main/java/com/optimism/backtest/infrastructure/rest/BacktestResource.java`
- [x] T043 [US2] Validate backtest simulation — daily rebalancing, 1% fee rate, calendar/threshold triggers in `OptimismBacktest/src/main/java/com/optimism/backtest/domain/service/BacktestSimulator.java` (FR-008)
- [x] T044 [US2] Verify `POST /api/backtest/{id}/backtest` returns timestamps, values, benchmark, metrics in `OptimismBacktest/src/main/java/com/optimism/backtest/infrastructure/rest/BacktestResource.java`
- [x] T045 [US2] Validate Monte Carlo — 5000 runs, 5-day block bootstrapping, P5/P50/P95 distributions in `OptimismBacktest/src/main/java/com/optimism/backtest/domain/service/MonteCarloSimulator.java` (FR-009)
- [x] T046 [US2] Verify `POST /api/backtest/monte-carlo` returns percentile distributions per `specs/001-financial-analysis-platform/contracts/api.md` in `OptimismBacktest/src/main/java/com/optimism/backtest/infrastructure/rest/BacktestResource.java`
- [x] T047 [US2] Verify performance — backtest <15s for 10-year period in `OptimismBacktest/src/test/java/com/optimism/backtest/domain/service/BacktestApplicationServiceTest.java` (SC-003)
- [x] T048 [US2] Verify performance — Monte Carlo <60s for 5000 runs in `OptimismBacktest/src/test/java/com/optimism/backtest/domain/service/BacktestApplicationServiceTest.java` (SC-004)
- [ ] T049 [US2] Validate edge case — weights exceeding 1.0 or negative rejected with validation error in `OptimismBacktest/src/main/java/com/optimism/backtest/domain/service/BacktestApplicationService.java`
- [x] T050 [US2] Validate edge case — Monte Carlo with 0 simulations handled gracefully with minimum count in `OptimismBacktest/src/main/java/com/optimism/backtest/domain/service/MonteCarloSimulator.java`
- [x] T051 [US2] Validate simulated tickers (VTISIM, TLTSIM, GLDSIM) for assets without Yahoo Finance coverage in `OptimismYahoo/src/main/java/com/optimism/yahoo/infrastructure/adapter/SimulatedPriceDataSource.java`

**Checkpoint**: Portfolio backtesting fully functional and independently testable

---

## Phase 5: User Story 3 — Investment Strategy Evaluation (Priority: P2)

**Goal**: An investor evaluates 8 pre-built strategies (Harry Browne, Barbell, ALMAT-100, etc.) with full backtest, Monte Carlo, rotation events, and configurable leverage.

**Independent Test**: Request Harry Browne strategy, verify strategy description, portfolio values, benchmark, rotation events, Monte Carlo results, and summary metrics.

### Implementation for User Story 3

- [ ] T052 [P] [US3] Verify all 8 strategy implementations — Harry Browne, Barbell, ALMAT-100, Three Yield, Quadrant, Macro Regime, Trend-Timed in `OptimismStrategies/src/main/java/com/optimism/strategies/domain/strategy/`
- [ ] T053 [P] [US3] Verify BacktestStrategy model — initialCapital, accumulating, steps, rebalanceFrequency, rebalanceThreshold in `OptimismBacktest/src/main/java/com/optimism/backtest/domain/model/BacktestStrategy.java`
- [ ] T054 [US3] Validate leverage support — 1x, 2x, 3x configurations in `OptimismStrategies/src/main/java/com/optimism/strategies/domain/strategy/InvestmentStrategy.java` (FR-010)
- [ ] T055 [US3] Verify `GET /api/strategies/{name}?leverage=1.0` returns full response per `specs/001-financial-analysis-platform/contracts/api.md` in respective controllers inside `OptimismStrategies/src/main/java/com/optimism/strategies/infrastructure/rest/`
- [ ] T056 [US3] Validate signal-based strategies (Three Yield, Quadrant) produce rotation events in `OptimismStrategies/src/main/java/com/optimism/strategies/domain/strategy/ThreeYieldInvestmentStrategy.java` and `OptimismStrategies/src/main/java/com/optimism/strategies/domain/strategy/QuadrantInvestmentStrategy.java`
- [ ] T057 [US3] Verify performance — strategy evaluations <30s in `OptimismStrategies/src/test/java/PortfolioTest.java` (SC-005)
- [ ] T058 [US3] Validate Monte Carlo integration for each strategy in `OptimismStrategies/src/main/java/com/optimism/strategies/domain/service/`
- [ ] T059 [US3] Validate leverage affects metrics correctly (higher returns, higher drawdowns) in `OptimismStrategies/src/main/java/com/optimism/strategies/domain/strategy/InvestmentStrategy.java`

**Checkpoint**: All 8 pre-built strategies functional and independently testable

---

## Phase 6: User Story 4 — Macro Economic Indicators (Priority: P2)

**Goal**: An investor views quadrant (growth vs inflation), three-yield composite, and ratio indicators to inform allocation decisions.

**Independent Test**: Request quadrant indicator, verify historical data points with classifications and current regime with recommended asset allocation.

### Implementation for User Story 4

- [ ] T060 [P] [US4] Verify FRED data fetcher — `OptimismFred/src/main/java/com/optimism/fred/domain/service/FredSeriesService.java` with CSV parsing and retry logic
- [ ] T061 [P] [US4] Verify QuadrantPoint record — date, deltaGrowth, deltaInflation, quadrant, action in `OptimismIndicators/src/main/java/com/optimism/indicators/quadrant/domain/model/QuadrantPoint.java`
- [ ] T062 [P] [US4] Verify ThreeYieldPoint record — date, inflationExpectation, realYield, yieldCurve, signal, action in `OptimismIndicators/src/main/java/com/optimism/indicators/threeyield/domain/model/ThreeYieldPoint.java`
- [ ] T063 [P] [US4] Verify RatioPoint record — date, ratioValue, average7, change, description in `OptimismIndicators/src/main/java/com/optimism/indicators/ratio/domain/model/RatioPoint.java`
- [ ] T064 [US4] Verify `GET /api/indicators/quadrant` returns history + current reading per `specs/001-financial-analysis-platform/contracts/api.md` in `OptimismIndicators/src/main/java/com/optimism/indicators/quadrant/infrastructure/rest/QuadrantResource.java`
- [ ] T065 [US4] Verify `GET /api/indicators/three-yield` returns history + current signal in `OptimismIndicators/src/main/java/com/optimism/indicators/threeyield/infrastructure/rest/ThreeYieldResource.java`
- [ ] T066 [US4] Verify `GET /api/indicators/ratios/{name}` — gold-oil, vti-gold, vti-oil, vix in `OptimismIndicators/src/main/java/com/optimism/indicators/ratio/infrastructure/rest/RatioIndicatorResource.java`
- [ ] T067 [US4] Validate quadrant classifications — Inflationary Boom, Deflationary Boom, Stagflation, Deflationary Bust in `OptimismIndicators/src/main/java/com/optimism/indicators/quadrant/domain/service/QuadrantService.java`
- [ ] T068 [US4] Validate three-yield signals — GOLD, BONDS, EQUITIES in `OptimismIndicators/src/main/java/com/optimism/indicators/threeyield/domain/service/ThreeYieldService.java`
- [ ] T069 [US4] Validate 7-month moving average calculation for ratio indicators in `OptimismIndicators/src/main/java/com/optimism/indicators/ratio/domain/service/RatioIndicatorService.java`
- [ ] T070 [US4] Verify performance — indicator queries <5s in `OptimismIndicators/src/main/java/com/optimism/indicators/quadrant/infrastructure/rest/QuadrantResource.java` (SC-006)
- [ ] T071 [US4] Validate edge case — FRED data gaps handled gracefully using available data points in `OptimismFred/src/main/java/com/optimism/fred/domain/service/FredSeriesService.java`

**Checkpoint**: All macro indicators functional and independently testable

---

## Phase 7: User Story 5 — User Account Management (Priority: P3)

**Goal**: A user registers, logs in, and manages favorites, watchlists, and portfolio lists with per-user isolation.

**Independent Test**: Register, login, add favorite, verify it appears, remove it, verify deletion.

### Implementation for User Story 5

- [x] T072 [P] [US5] Verify User entity — username (unique), BCrypt password, role, createdAt, lastLogin in `OptimismUser/src/main/java/com/optimism/user/entity/User.java`
- [x] T073 [P] [US5] Verify Favorite entity — user (FK), symbol, addedAt, unique constraint (user_id, symbol) in `OptimismUser/src/main/java/com/optimism/user/entity/Favorite.java`
- [x] T074 [P] [US5] Verify Watchlist entity — user (FK), symbol, addedAt, unique constraint (user_id, symbol) in `OptimismUser/src/main/java/com/optimism/user/entity/Watchlist.java`
- [x] T075 [P] [US5] Verify Portfolio entity — user (FK), symbol, addedAt, unique constraint (user_id, symbol) in `OptimismUser/src/main/java/com/optimism/user/entity/Portfolio.java`
- [ ] T076 [US5] Verify `POST /api/auth/register` creates user with hashed password per `specs/001-financial-analysis-platform/contracts/api.md` in `OptimismUser/src/main/java/com/optimism/user/resource/AuthResource.java`
- [ ] T077 [US5] Verify `POST /api/auth/login` returns JWT token (2h expiry) per `specs/001-financial-analysis-platform/contracts/api.md` in `OptimismUser/src/main/java/com/optimism/user/resource/AuthResource.java`
- [ ] T078 [US5] Verify favorites CRUD — GET, POST, DELETE endpoints per `specs/001-financial-analysis-platform/contracts/api.md` in `OptimismUser/src/main/java/com/optimism/user/resource/FavoriteResource.java`
- [ ] T079 [US5] Verify watchlist CRUD — GET, POST, DELETE endpoints in `OptimismUser/src/main/java/com/optimism/user/infrastructure/rest/WatchlistResource.java`
- [ ] T080 [US5] Verify portfolio CRUD — GET, POST, DELETE endpoints in `OptimismScreener/src/main/java/com/optimism/screener/infrastructure/resource/PortfolioResource.java`
- [ ] T081 [US5] Validate user-scoped isolation — user A cannot see user B's favorites in `OptimismUser/src/main/java/com/optimism/user/resource/FavoriteResource.java`
- [ ] T082 [US5] Verify performance — auth <2s, authenticated requests <100ms overhead in `OptimismUser/src/main/java/com/optimism/user/resource/AuthResource.java` (SC-008)
- [ ] T083 [US5] Validate duplicate favorite detection — returns 409 Conflict in `OptimismUser/src/main/java/com/optimism/user/resource/FavoriteResource.java`
- [ ] T084 [US5] Validate user data retained indefinitely until user deletes in `OptimismUser/src/main/java/com/optimism/user/resource/FavoriteResource.java` (FR-020)

**Checkpoint**: User account management fully functional and independently testable

---

## Phase 8: Polish & Cross-Cutting Concerns

**Purpose**: Improvements that affect multiple user stories

- [ ] T085 [P] Validate all endpoint responses match `specs/001-financial-analysis-platform/contracts/api.md` schema exactly
- [ ] T086 [P] Validate structured logging output for all data fetch operations in `OptimismScreener/src/main/java/com/optimism/screener/domain/service/TickerLoader.java` (FR-017)
- [ ] T087 [P] Validate cache hit/miss logging across all three tiers in `OptimismScreener/src/main/java/com/optimism/screener/domain/cache/MyCache.java`
- [ ] T088 [P] Validate auth event logging — login success/failure, token expiry in `OptimismUser/src/main/java/com/optimism/user/resource/AuthResource.java`
- [ ] T089 Run `specs/001-financial-analysis-platform/quickstart.md` validation scenarios end-to-end (7 scenarios)
- [ ] T090 Verify all success criteria SC-001 through SC-010 are met
- [ ] T091 [P] Verify OptimismGuru module remains disabled (commented out in root `pom.xml`)
- [ ] T092 [P] Verify integration tests skip by default (`<skipITs>true</skipITs>`) in root `pom.xml`
- [ ] T093 Validate no implementation details leak into `specs/001-financial-analysis-platform/spec.md` (sanitized state maintained)
- [ ] T094 Verify Docker configuration in `OptimismCore/src/main/docker/` (JVM, native, native-micro)
- [ ] T095 Final build verification — `mvnw.cmd clean test` passes with 0 failures at the repository root

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No dependencies — can start immediately
- **Foundational (Phase 2)**: Depends on Setup completion — BLOCKS all user stories
- **User Stories (Phase 3-7)**: All depend on Foundational phase completion
  - US1 (Stock Screening) and US2 (Backtesting) are P1 — implement first
  - US3 (Strategies) and US4 (Indicators) are P2 — can run parallel after US1/US2
  - US5 (User Accounts) is P3 — lowest priority, can run last or parallel
- **Polish (Phase 8)**: Depends on all desired user stories being complete

### User Story Dependencies

- **US1 Stock Screening (P1)**: Can start after Foundational — No dependencies on other stories
- **US2 Backtesting (P1)**: Can start after Foundational — Independent of US1 (different data paths)
- **US3 Strategies (P2)**: Depends on US2 (strategies use backtesting engine) and US1 (stock data)
- **US4 Indicators (P2)**: Depends on US1 (stock data for ratio indicators) and FRED data
- **US5 User Accounts (P3)**: Can start after Foundational — Independent of US1-US4

### Within Each User Story

- Entity validation before endpoint validation
- Core logic before integration
- Performance validation after functional validation
- Edge case testing last

### Parallel Opportunities

- All Setup tasks marked [P] can run in parallel
- All Foundational tasks marked [P] can run in parallel (within Phase 2)
- Once Foundational phase completes, US1 and US2 can start in parallel (both P1)
- US3 and US4 can start in parallel after US1/US2 complete
- US5 can run in parallel with any other story
- All entity validations within a story marked [P] can run in parallel

---

## Parallel Example: User Story 1

```bash
# Launch all entity validations together:
Task: "Verify TickerLoader reads 416 tickers from src/main/resources/tickers"
Task: "Validate Yahoo Finance client authentication in YahooFinanceClient.java"
Task: "Validate bond yield fetching from Investing.com in InvestingBondYieldAdapter.java"

# Then launch endpoint validations together:
Task: "Verify GET /valuation/{symbol} endpoint"
Task: "Verify GET /api/stocks?symbols=X,Y endpoint"
Task: "Verify GET /api/stocks/cached endpoint"
```

---

## Implementation Strategy

### MVP First (US1 + US2)

1. Complete Phase 1: Setup
2. Complete Phase 2: Foundational (CRITICAL — blocks all stories)
3. Complete Phase 3: User Story 1 (Stock Screening)
4. Complete Phase 4: User Story 2 (Backtesting)
5. **STOP and VALIDATE**: Both P1 stories independently testable
6. Deploy/demo if ready

### Incremental Delivery

1. Setup + Foundational → Foundation ready
2. US1 (Stock Screening) → Test independently → Deploy/Demo (MVP!)
3. US2 (Backtesting) → Test independently → Deploy/Demo (Full MVP!)
4. US3 (Strategies) → Test independently → Deploy/Demo
5. US4 (Indicators) → Test independently → Deploy/Demo
6. US5 (User Accounts) → Test independently → Deploy/Demo
7. Each story adds value without breaking previous stories

### Parallel Team Strategy

With multiple developers:

1. Team completes Setup + Foundational together
2. Once Foundational is done:
   - Developer A: US1 (Stock Screening) + US3 (Strategies)
   - Developer B: US2 (Backtesting) + US4 (Indicators)
   - Developer C: US5 (User Accounts) + Phase 8 (Polish)
3. Stories complete and integrate independently

---

## Notes

- [P] tasks = different files, no dependencies
- [Story] label maps task to specific user story for traceability
- Each user story should be independently completable and testable
- This is a validation/documentation task list — codebase already exists
- Commit after each task or logical group
- Stop at any checkpoint to validate story independently
- Avoid: vague tasks, same file conflicts, cross-story dependencies that break independence
- Total tasks: 95 (Setup: 10, Foundational: 9, US1: 18, US2: 14, US3: 8, US4: 12, US5: 13, Polish: 11)
