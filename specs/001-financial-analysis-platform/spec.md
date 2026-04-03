# Feature Specification: Optimism Financial Analysis Platform

**Feature Branch**: `001-financial-analysis-platform`

**Created**: 2026-06-24

**Status**: Draft

**Input**: User description: "Build the spec from the existing Optimism codebase — a financial analysis platform for stock screening, valuation, backtesting, macro indicators, and investment strategies."

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Stock Screening and Valuation (Priority: P1)

An investor logs in and screens stocks from a universe of 416 tickers. The system fetches financial data from external sources, calculates quality/value/momentum scores, classifies each stock (e.g., "Quality Compounder", "Value Buy"), and computes an intrinsic value using multiple valuation methods. The investor can view cached results, retry failed tickers, and persist daily snapshots for historical comparison.

**Why this priority**: Core value proposition — users need to identify undervalued, high-quality stocks. All other features depend on having stock data available.

**Independent Test**: Log in, request valuation for a single ticker (e.g., AAPL), verify the response includes derived metrics (ROIC, WACC, EVA Yield), 7 sub-scores, a final composite score, a status classification, and a calculated intrinsic price.

**Acceptance Scenarios**:

1. **Given** a user is authenticated, **When** they request a valuation for a specific ticker, **Then** the system returns inputs (price, market cap, debt, cash, EBITDA, etc.), derived metrics (ROIC, WACC, EVA Yield), 7 sub-scores (Quality, Value, Growth, Momentum, Profitability, Financial Strength, Moat), a final weighted score, a status classification, and a calculated intrinsic price.
2. **Given** the system has loaded tickers at startup, **When** a user requests stock data for specific symbols, **Then** the system returns cached or freshly fetched StockMetrics for each ticker including sector, price, P/E, valuation, scores, and tags.
3. **Given** a daily snapshot exists in the database, **When** a user requests stock data for a specific date, **Then** the system returns all cached stock metrics for that date.
4. **Given** a ticker failed to load, **When** a user retries the ticker, **Then** the system evicts the cached entry and re-fetches from the external source.
5. **Given** the in-memory cache is populated, **When** a user requests cached stock data, **Then** all currently cached stocks are returned without hitting the database or external APIs.

---

### User Story 2 - Portfolio Backtesting (Priority: P1)

An investor creates a custom portfolio with multiple assets and specified weights, then runs a backtest over a historical date range. The system fetches historical price data, simulates daily portfolio rebalancing with transaction costs, and returns performance metrics (CAGR, volatility, max drawdown, Sharpe ratio). The investor can also run Monte Carlo simulations to understand the range of possible outcomes.

**Why this priority**: Backtesting is the second core capability — investors need to validate strategies before committing capital.

**Independent Test**: Create a custom portfolio (60% QQQ, 40% TLT), run a backtest from 2020-01-01 to 2025-01-01, verify the response includes portfolio values over time, benchmark comparison, and computed metrics.

**Acceptance Scenarios**:

1. **Given** a user is authenticated, **When** they create a custom portfolio with assets and weights summing to 1.0, **Then** the portfolio is persisted and an ID is returned.
2. **Given** a saved portfolio, **When** the user runs a backtest with start and end dates, **Then** the system returns timestamps, portfolio values, benchmark values, rebalance events, asset distribution history, and computed metrics (CAGR, volatility, drawdown, Sharpe ratio, total return).
3. **Given** a saved portfolio, **When** the user runs a Monte Carlo simulation with 5000 simulations, **Then** the system returns P5/P50/P95 distributions for final values, CAGRs, and max drawdowns.
4. **Given** portfolio weights do not sum to 1.0, **When** the user attempts to save, **Then** the system rejects with a validation error.

---

### User Story 3 - Investment Strategy Evaluation (Priority: P2)

An investor evaluates pre-built investment strategies (Harry Browne Permanent Portfolio, Barbell, ALMAT-100, Three Yield Tactical, Quadrant Portfolio, Macro Regime, Trend-Timed). Each strategy returns a full backtest with Monte Carlo simulation, strategy description, rotation events, and performance metrics. The investor can apply leverage (1x, 2x, 3x) to compare risk/return profiles.

**Why this priority**: Pre-built strategies provide immediate value without requiring the user to design their own portfolio. Enables comparison of well-known approaches.

**Independent Test**: Request the Harry Browne strategy, verify the response includes strategy description, portfolio values, benchmark comparison, rotation events, Monte Carlo results, and summary metrics.

**Acceptance Scenarios**:

1. **Given** a user is authenticated, **When** they request the Harry Browne strategy, **Then** the system returns the strategy description, historical portfolio values, benchmark values, rotation events, asset distribution history, Monte Carlo results, and metrics (CAGR, drawdown, Sharpe, total return).
2. **Given** a user requests a strategy with leverage=2.0, **When** the backtest runs, **Then** the returned metrics reflect the leveraged portfolio (higher returns, higher drawdowns).
3. **Given** a signal-based strategy (Three Yield, Quadrant), **When** the system evaluates it, **Then** rotation events are recorded showing which asset was selected based on macro signals and when rotations occurred.

---

### User Story 4 - Macro Economic Indicators (Priority: P2)

An investor views macro economic indicators to inform their allocation decisions: a Gavekal-style quadrant (growth vs inflation momentum), a three-yield composite signal (inflation expectations, real yields, yield curve), and ratio indicators (Gold/Oil, VTI/Gold, VTI/Oil, VIX). The system fetches data from economic data providers and financial markets, computes signals, and returns historical series with current readings.

**Why this priority**: Macro indicators guide tactical allocation decisions and provide context for strategy selection.

**Independent Test**: Request the quadrant indicator, verify the response includes historical data points with quadrant classifications and the current regime with recommended asset allocation.

**Acceptance Scenarios**:

1. **Given** a user is authenticated, **When** they request the quadrant indicator, **Then** the system returns historical data points (each with date, growth delta, inflation delta, quadrant classification, recommended action) and the current reading.
2. **Given** a user requests the three-yield indicator, **Then** the system returns historical composite signals (inflation expectation, real yield, yield curve) with the current dominant signal (GOLD, BONDS, or EQUITIES).
3. **Given** a user requests a ratio indicator (e.g., Gold/Oil), **Then** the system returns monthly ratio values with 7-month moving averages and month-over-month changes.

---

### User Story 5 - User Account Management (Priority: P3)

A user registers an account, logs in to receive a session token, and manages their personal lists: favorites (quick-access tickers), watchlists (monitored stocks), and portfolio (stocks they own). All user data is scoped per-user and protected by authentication.

**Why this priority**: User accounts enable personalization but the core analysis features work without persistent user state.

**Independent Test**: Register, log in, add a favorite, verify it appears in the favorites list, remove it, and verify deletion.

**Acceptance Scenarios**:

1. **Given** a new user, **When** they register with a username and password, **Then** a user account is created with a securely hashed password and default "user" role.
2. **Given** valid credentials, **When** a user logs in, **Then** the system returns a session token (2-hour expiry) and stores it securely.
3. **Given** an authenticated user, **When** they add a ticker to favorites, **Then** the favorite is persisted and scoped to that user only.
4. **Given** an authenticated user, **When** they request another user's favorites, **Then** they only see their own favorites (user-scoped isolation).

---

### Edge Cases

- What happens when an external data source is unavailable? The system serves cached data or daily snapshots, degrading gracefully rather than crashing.
- What happens when the ticker file has a prose header on line 1? The parser skips non-ticker lines (empty or `#`-prefixed), but the first line of the tickers file is plain text — it must not be parsed as a ticker symbol.
- What happens when a user requests a valuation for an invalid ticker? The system returns an error status with appropriate messaging.
- What happens when cache expires during a request? The system transparently falls back to the database tier, then to the external API tier.
- What happens when portfolio weights exceed 1.0 or are negative? The system rejects the portfolio with a validation error.
- What happens when a Monte Carlo simulation is requested with 0 simulations? The system should handle gracefully with a minimum simulation count.
- What happens when economic data series has gaps? The system uses the available data points and computes indicators on the existing timeline.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: System MUST authenticate users via secure session tokens (issued on login, 2-hour expiry) delivered through standard browser mechanisms.
- **FR-002**: System MUST fetch financial data for 416 stock tickers at startup and daily at a scheduled time, persisting results as daily snapshots.
- **FR-003**: System MUST implement a three-tier data fallback: in-memory cache → persistent daily snapshots → external API (auto-save result).
- **FR-004**: System MUST calculate intrinsic value for any stock using a hybrid of 4 valuation methods (earnings/P-E 35%, FCF 35%, book value 15%, EV/EBITDA 15%), clamped to 40%-300% of market price.
- **FR-005**: System MUST score stocks on 7 dimensions (Quality, Value, Growth, Momentum, Profitability, Financial Strength, Moat) on a 0-10 scale with configurable weights.
- **FR-006**: System MUST classify stocks into status categories: QUALITY_COMPOUNDER, VALUE_BUY, HIGH_GROWTH, SPECULATIVE, DESTROYING_VALUE, or UNKNOWN.
- **FR-007**: System MUST support custom portfolio creation with asset weights validated to sum to 1.0.
- **FR-008**: System MUST run historical backtests with daily rebalancing, transaction cost modeling (1% fee rate), and support for calendar-based (monthly/quarterly/yearly) and threshold-based rebalance triggers.
- **FR-009**: System MUST run Monte Carlo simulations (default 5000 runs) using statistical resampling from historical returns, producing P5/P50/P95 percentile distributions.
- **FR-010**: System MUST provide 8 pre-built investment strategies with configurable leverage (1x-3x), each returning full backtest results and Monte Carlo analysis.
- **FR-011**: System MUST compute macro indicators using economic data: Quadrant (growth vs inflation), Three Yield composite (inflation expectations, real yields, yield curve), and ratio indicators (Gold/Oil, VTI/Gold, VTI/Oil, VIX).
- **FR-012**: System MUST manage per-user lists (favorites, watchlists, portfolio) with user-scoped isolation — users can only access their own data.
- **FR-013**: System MUST persist stock data snapshots by date, enabling historical queries (e.g., "show me all stocks on 2026-06-20").
- **FR-014**: System MUST support client-side routing for single-page application navigation.
- **FR-015**: System MUST fetch sovereign bond yields from external financial data providers for use as the risk-free rate in CAPM calculations.
- **FR-016**: System MUST authenticate with external financial data providers using secure session management with automatic credential refresh.
- **FR-017**: System MUST emit structured logs for data fetch operations (success/failure, source, duration), cache hits/misses, and user authentication events (login success/failure, token expiry).
- **FR-018**: System MUST return JSON responses for all REST endpoints. No formal API versioning — breaking changes avoided via additive-only evolution.
- **FR-019**: System MUST handle concurrent read access to shared data (stock metrics, indicators) without locking. Write operations (favorites, portfolios) use optimistic concurrency — last-write-wins with conflict detection.
- **FR-020**: System MUST retain daily stock snapshots for 365 days. Snapshots older than 365 days are purged during scheduled maintenance. User data (favorites, watchlists, portfolios) is retained indefinitely until the user deletes it.

### Key Entities

- **User**: Represents an authenticated account with username, securely hashed password, role, creation date, and last login. Has one-to-many relationships with favorites, watchlists, and portfolios.
- **Stock Metrics**: Represents a stock's complete analysis — financial data, valuation scores, tags (quality/momentum/value tiers), and status classification. Cached in memory and persisted as daily snapshots.
- **Valuation Data**: Represents a stock's intrinsic value analysis — financial inputs, derived metrics (ROIC, WACC, EVA Yield), 7 sub-scores, final composite score, status, and calculated intrinsic price.
- **Custom Portfolio**: Represents a user-defined portfolio with named assets and weights. Has one-to-many portfolio assets and an associated backtest result.
- **Backtest Result**: Represents a historical simulation outcome — timestamps, portfolio values, benchmark values, rebalance events, asset distribution, and computed metrics (CAGR, volatility, drawdown, Sharpe).
- **Monte Carlo Simulation**: Represents probabilistic outcomes — N simulation paths with P5/P50/P95 distributions for final values, CAGRs, and max drawdowns.
- **Daily Cache**: Represents a daily snapshot of all stock metrics, keyed by date and symbol, enabling historical queries.
- **Quadrant Data Point**: Represents a macro regime reading — date, growth delta, inflation delta, quadrant classification (Inflationary Boom, Deflationary Boom, Stagflation, Deflationary Bust), and recommended asset allocation.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Users can retrieve a complete stock valuation (inputs, derived metrics, 7 scores, intrinsic price) for any of 416 tickers within 10 seconds on cache hit, within 30 seconds on cache miss.
- **SC-002**: The system loads and caches all 416 tickers at startup without crashing, completing within 30 minutes on first run (subsequent runs use daily snapshot and complete in under 1 minute).
- **SC-003**: Users can run a backtest for a 2-asset portfolio over a 10-year period and receive results (including chart data and metrics) within 15 seconds.
- **SC-004**: Monte Carlo simulations with 5000 runs complete within 60 seconds and produce statistically meaningful P5/P50/P95 distributions.
- **SC-005**: Pre-built strategy evaluations return full results (backtest + Monte Carlo) within 30 seconds.
- **SC-006**: Macro indicator queries return current readings and historical series within 5 seconds.
- **SC-007**: The three-tier fallback system ensures that if an external API is unavailable, users still receive cached or daily-snapshot data with no error, maintaining 99% data availability during market hours.
- **SC-008**: User authentication completes in under 2 seconds, and authenticated API requests add less than 100ms overhead vs unauthenticated requests.
- **SC-009**: Daily snapshot persistence enables historical queries for any date within the last 365 days.
- **SC-010**: Portfolio weight validation rejects invalid portfolios (weights not summing to 1.0) with a clear error message before any backtest computation begins.

## Clarifications

### Session 2026-06-24

- Q: What is explicitly out of scope? → A: Automated trading, mobile apps, real-time market data, multi-tenant SaaS, user-configurable scoring weights, portfolio rebalancing automation, social features, data export, options/backtesting derivatives, news/sentiment analysis.
- Q: What observability is required? → A: Structured logging for data fetch operations, cache hits/misses, and user auth events. No metrics/tracing.
- Q: What API response format and versioning? → A: JSON responses for all endpoints. No formal versioning — additive-only evolution.
- Q: How to handle concurrent access? → A: No locking for reads. Write operations use optimistic concurrency — last-write-wins with conflict detection.
- Q: What is the data retention policy? → A: Daily stock snapshots retained for 365 days (purged after). User data retained indefinitely until user deletes.

## Out of Scope

The following capabilities are explicitly excluded from this feature:

- **Automated Trading**: The platform does not execute buy/sell orders or connect to brokerages. It is analysis-only.
- **Mobile Applications**: No native iOS/Android apps. The SPA is designed for desktop browsers.
- **Real-Time Market Data**: Prices are fetched on-demand or via scheduled batch jobs, not via WebSocket streaming.
- **Multi-Tenant SaaS**: No billing, subscription tiers, or tenant isolation. Designed for single-user or small-team self-hosted use.
- **User-Configurable Scoring Weights**: Scoring weights are hardcoded — users cannot adjust them via the API or UI.
- **Portfolio Rebalancing Automation**: The system simulates rebalancing in backtests only — it does not generate or execute rebalancing orders.
- **Social Features**: No sharing, collaboration, or social feeds between users.
- **Data Export**: No CSV/PDF/Excel export of results (analysis is viewed in-app only).
- **Backtesting for Options/Derivatives**: Only supports equities and ETFs in backtests.
- **News/Sentiment Analysis**: No news feeds or sentiment scoring.

## Assumptions

- The platform is a single-user or small-team tool — no multi-tenant scaling requirements beyond per-user data isolation.
- External API rate limits are handled by the three-tier fallback pattern, not by explicit rate-limiting logic.
- The ticker universe (~416 symbols) is maintained in a static text file, not dynamically managed by users.
- Historical price data for backtesting uses simulated tickers (VTISIM, TLTSIM, GLDSIM, etc.) for assets without direct market data coverage.
- The system runs on a single database — no distributed database or clustering requirements.
- Investment strategy allocations and scoring weights are hardcoded — not user-configurable via the API.
- The SPA frontend is served as static files from the same server — no separate CDN or frontend deployment.
- External financial data provider authentication is the only external API requiring session management; other data sources are accessed without authentication.
- Bond yield data from external financial providers uses web scraping and may break if the site structure changes.
- The platform targets a modern Java runtime and Quarkus framework — runtime environment is fixed.

## Checklist Status

| Category | Status |
|----------|--------|
| No implementation details | ✓ |
| Focused on user value | ✓ |
| Written for non-technical stakeholders | ✓ |
| All mandatory sections completed | ✓ |
| Requirements are testable | ✓ |
| Success criteria are measurable | ✓ |
| Edge cases identified | ✓ |
| Scope clearly bounded | ✓ |
