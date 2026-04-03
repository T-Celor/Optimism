# Optimism Platform - Full Technical Specification

> Generated: 2026-06-24 | Source: Complete codebase analysis

---

## Table of Contents

1. REST API Endpoints
2. Service Classes and Business Logic
3. Entity and Data Models
4. Authentication Flow
5. Stock Screener Flow
6. Valuation Flow
7. Backtest Flow
8. Indicator Flows
9. Strategy Flows
10. Yahoo Finance Integration
11. FRED Integration
12. Investing.com Integration
13. Caching Architecture
14. SPA Filter and Routing

---

## 1. REST API Endpoints

### 1.1 Authentication (AuthResource.java - OptimismUser)
Base path: /api/auth

POST /api/auth/register
  Registers a new user. CURRENTLY DISABLED - returns HTTP 403.
  Request body: { "username": "...", "password": "..." }

POST /api/auth/login
  Authenticates via BCrypt. On success: updates lastLogin, generates JWT (2h expiry),
  sets httpOnly cookie "jwt" (24h max-age). Returns { userId, username, token, message }.
  On failure: HTTP 401 { "error": "Invalid credentials" }.

GET /api/auth/user/{userId}
  Retrieves user profile: { userId, username, role, createdAt, lastLogin }.

### 1.2 Favorites (FavoriteResource.java - OptimismUser)
Base path: /api/favorites

GET /api/favorites/user/{userId}
  Returns JSON array of ticker symbol strings the user has favorited.

POST /api/favorites/user/{userId}
  Adds a symbol. Body: { "symbol": "AAPL" }. Returns { message, symbol }.

DELETE /api/favorites/user/{userId}/{symbol}
  Removes a favorited symbol.

### 1.3 Watchlist (WatchlistResource.java - OptimismUser)
Base path: /api/watchlist

GET /api/watchlist/user/{userId}
  Retrieves all watchlist symbols via WatchlistService.

POST /api/watchlist/user/{userId}
  Body: { "symbol": "TICKER" }. Returns 400 if blank.

DELETE /api/watchlist/user/{userId}/{symbol}
  Removes from watchlist.

### 1.4 Portfolio (PortfolioResource.java - OptimismScreener)
Base path: /api/portfolio

GET /api/portfolio/user/{userId}
  Returns JSON array of portfolio ticker symbols.

POST /api/portfolio/user/{userId}
  Body: { "symbol": "TICKER" }. Validates non-empty.

DELETE /api/portfolio/user/{userId}/{symbol}
  Removes from portfolio.

### 1.5 Stock Screener (StockResource.java - OptimismScreener)
Base path: /api

GET /api/stocks?symbols=AAPL,MSFT
  Comma-separated tickers. Returns full StockMetrics for each (fresh or cached).

GET /api/stocks/cached
  All StockMetrics currently in Caffeine cache.

GET /api/stocks/failed
  Cached stocks whose status contains "Error".

POST /api/stocks/retry/{symbol}
  Evicts symbol from cache and DB, re-fetches from scratch.

POST /api/clear-cache
  Wipes entire in-memory cache.

POST /api/stocks/save-to-db
  Persists all cached StockMetrics into daily_cache table with today date.

GET /api/stocks/db/{date}
  Retrieves daily_cache entries for given ISO date.

DELETE /api/stocks/db/today
  Deletes all daily_cache rows for current date.

DELETE /api/stocks/db/{date}
  Deletes all daily_cache rows for specified date.

### 1.6 Yahoo Finance Ticker (FinanceResource.java - OptimismYahoo)
Base path: /finance/ticker

GET /finance/ticker/single?ticker=AAPL&accumulating=true
  Fetches historical chart data, computes CAGR, volatility, drawdown, Sharpe, recovery ratio.
  Returns StockMetrics (reactive Uni).

GET /finance/ticker/multiple?tickers=AAPL,MSFT&accumulating=true
  Fetches multiple tickers in parallel, normalizes timestamps.

### 1.7 Valuation (ValuationResource.java - OptimismValuation)
Base path: /valuation

GET /valuation/{symbol}
  Full intrinsic-value pipeline. Returns ValuationData with inputs, derived metrics
  (ROIC, WACC, EVA Yield), 7 sub-scores, final score, status, and calculated intrinsic price.

### 1.8 Bond Yield (InvestingResource.java - OptimismInvesting)
Base path: /investing

GET /investing/bond/{country}
  Scrapes Investing.com for 10-year sovereign bond yield. Returns BigDecimal (decimal form).

### 1.9 Indicators (OptimismIndicators)

GET /api/indicators/quadrant?roc=1&momentum=24
  Returns MatrixResponse: { history: [DataPoint], current: DataPoint, message }.
  DataPoint: date, deltaGrowth, deltaInflation, x, y, quadrant, action, eventName.

GET /api/indicators/three-yield?smoothing=5
  Returns ThreeYieldResponse: { history: [ThreeYieldPoint], current, message }.
  ThreeYieldPoint: date, inflationExpectation, realYield, yieldCurve, signal, action.

GET /api/indicators/ratios/gold-oil
GET /api/indicators/ratios/vti-gold
GET /api/indicators/ratios/vti-oil
GET /api/indicators/ratios/vix
  Each returns List of RatioPoint (reactive Uni).
  RatioPoint: date, ratioValue, average7, change, description.

### 1.10 Backtest (BacktestResource.java - OptimismBacktest)
Base path: /api/backtest

POST /api/backtest
  Creates/updates CustomPortfolio. Body: { userId, name, assets: [{ assetId, weight }] }.
  Validates weights sum to 1.0.

GET /api/backtest/{id}
  Retrieves CustomPortfolio by ID.

GET /api/backtest/user/{userId}
  Lists all CustomPortfolios for a user.

POST /api/backtest/{id}/backtest
  Runs backtest for stored portfolio. Body: { startDate, endDate }. Returns BacktestResult.

GET /api/backtest/{id}/backtest
  Retrieves latest BacktestResult for a portfolio.

POST /api/backtest/simulate
  Advanced backtest with multi-step allocations. Body: { initialCapital, accumulating,
  benchmarkTicker, rebalanceFrequency, rebalanceThreshold, isRelativeThreshold,
  steps: [{ startDate, assets: [{ ticker, weight, leverage }] }] }.
  Returns BacktestMetrics (reactive Uni).

POST /api/backtest/monte-carlo?simulations=5000
  Monte Carlo simulation. Same request body as /simulate.
  Returns MonteCarloSimulation with P5/P50/P95 distributions.

### 1.11 Strategies (OptimismStrategies)

All strategy endpoints: GET with optional ?leverage= param, returning Uni of BacktestResponseDTO.

GET /api/strategies/harry-browne?leverage=1.0       (HarryBrowneService)
GET /api/strategies/barbell-portfolio?leverage=2.0   (BarbellPortfolioService)
GET /api/strategies/almat100?leverage=3.0            (ALMAT100Service)
GET /api/strategies/almat100-btcsim?leverage=3.0     (ALMAT100BTCSIMService)
GET /api/strategies/threeyield?leverage=1.0          (YieldStrategyService)
GET /api/strategies/quadrant?leverage=1.0            (QuadrantStrategyService)
GET /api/strategies/macro-regime?leverage=1           (MacroRegimeStrategyService)
GET /api/strategies/trendtimed?leverage=1.0          (TrendTimedStrategyService)

Response: BacktestResponseDTO with strategy description, timestamps, portfolio values,
benchmark values, rotation events, distribution history, macro history, Monte Carlo results,
and summary metrics (CAGR, drawdown, Sharpe, total return).

---

## 2. Service Classes and Business Logic

### 2.1 OptimismUser Module

WatchlistService
  - getUserWatchlist(userId) returns List of symbol strings
  - addToWatchlist(userId, symbol) validates and persists
  - removeFromWatchlist(userId, symbol)

Favorite and Portfolio logic is embedded in Panache entity static methods (addFavorite, removeFavorite, addToPortfolio, removeFromPortfolio).

### 2.2 OptimismScreener Module

ScreenerService
  - getAllMetrics(symbol) is the public entry point returning StockMetrics entity
  - getStockMetrics(symbol) returns ScreenerStockMetrics domain model
  - Flow: check StockMetricsCache port -> if miss, fetch via StockMetricsFetcher port -> apply tags -> save to cache
  - Tagging: qualityScore >= 8 is HIGH_QUALITY, >= 6 is MEDIUM_QUALITY, else LOW_QUALITY
  - Same tiering for momentum (STRONG/MEDIUM/WEAK_MOMENTUM) and value (ATTRACTIVE/FAIR/POOR_VALUE)

TickerLoader
  - Observes StartupEvent and loads tickers asynchronously
  - Scheduled daily at 01:00 via @Scheduled(cron = "0 0 1 * * ?")
  - Reads configurable ticker file (app.ticker.file), skips blanks and lines starting with #
  - Iterates all tickers calling ScreenerService.getAllMetrics() for each

MyCache (Caffeine-backed)
  - Wraps Quarkus Cache named "mycache"
  - Tracks keys via CopyOnWriteArrayList of strings
  - putStockMetrics(symbol, metrics, persist) stores in cache and optionally saves to DailyCache
  - getOrLoadFromDb(symbol, date) implements three-tier lookup: memory -> daily_cache -> null
  - saveToDatabase(date) bulk-persists all cached entries
  - loadFromDatabase(date) bulk-loads from daily_cache into memory
  - removeAndUnloadFromDb(symbol) evicts from both cache and DB

MyCacheMetricsAdapter (implements StockMetricsCache port)
  - Bridges MyCache to the ScreenerService domain layer
  - Maps between ScreenerStockMetrics (domain) and StockMetrics (entity)

### 2.3 OptimismValuation Module

ValuationApplicationService (orchestrator)
  - evaluate(symbol) returns ValuationData
  - Pipeline: fetch CompanyFinancialData from Yahoo -> fetch risk-free rate from Investing.com -> compute derived metrics -> score stock

ValuationCalculator
  - calculateDerivedMetrics(financials, riskFreeRate) returns ValuationDerivedMetrics record
  - Capital Invested = equity + debt - max(cash - 0.05*revenue, 0)
  - NOPAT = EBIT * (1 - taxRate), with EBITDA-based fallback using sector D/A ratios
  - ROIC = NOPAT / Capital Invested
  - WACC uses CAPM: Re = Rf + beta*ERP (beta clamped 0.6-2.0, ERP=5%)
  - Cost of Debt from interestExpense/debt with sector-based defaults
  - EVA = NOPAT - Capital*WACC; EVA Yield = EVA / Capital

ScoringService
  - scoreStock(financials, derivedMetrics) returns ValuationData
  - Seven sub-scores each on 0-10 scale:
    Quality: 40% ROIC spread, 25% operating margin, 20% FCF margin, 15% revenue growth
    Value: 35% inverse P/E, 25% inverse EV/EBITDA, 25% EVA yield, 15% FCF yield
    Growth: 50% revenue growth, 50% earnings growth
    Momentum: 50% price (52-week), 20% earnings, 20% revenue, 10% analyst recommendation
    Profitability: 70% ROIC-WACC spread, 30% ROIC level
    Financial Strength: 40% debt/equity, 30% current ratio, 30% cash/debt
    Moat: 30% gross margin, 30% operating margin, 25% ROIC consistency, 15% low beta
  - Final score: Quality 22%, Value 18%, Growth 18%, Profitability 15%, Momentum 10%, FS 10%, Moat 7%
  - Status: QUALITY_COMPOUNDER, VALUE_BUY, HIGH_GROWTH, SPECULATIVE, DESTROYING_VALUE, UNKNOWN
  - Intrinsic value: hybrid of 4 methods (earnings/P/E 35%, FCF 35%, book value 15%, EV/EBITDA 15%)
  - Safety limits: clamped to 40%-300% of current market price

### 2.4 OptimismYahoo Module

StockService
  - getStockMetrics(ticker, accumulating) returns Uni of StockMetrics
  - getMultipleStockMetrics(tickers, accumulating) returns Uni of List
  - Delegates to StockDataSource port, then computes financial ratios via FinanceCalculator
  - Normalizes timestamps across multiple tickers to shortest series

FinanceCalculator (static utility class)
  - calculateCAGR(values): (end/start)^(1/years) - 1 with 252 trading days/year
  - calculateDailyReturns(values): day-over-day percentage changes
  - calculateAnnualizedVolatility(values): stddev of daily returns * sqrt(252)
  - calculateMaxDrawdown(values): peak-to-trough percentage
  - calculateSharpeRatio(annualizedReturn, riskFreeRate, volatility)
  - calculateRecoveryRatio(totalReturnPercent, maxDrawdownPercent)
  - calculateTotalReturn(values): (end - start) / start

YahooAuthService
  - Manages Yahoo Finance cookie + crumb authentication
  - Step 1: GET fc.yahoo.com to harvest cookies via CookieManager
  - Step 2: GET query1.finance.yahoo.com/v1/test/getcrumb with cookies
  - Caches crumb and cookie for 20 minutes, auto-refreshes on expiry

### 2.5 OptimismBacktest Module

BacktestApplicationService (orchestrator)
  - runBacktest(params, startDate, endDate) -> Uni of BacktestMetrics
    Builds BacktestStrategy, fetches historical price data for all tickers + benchmark, runs simulator
  - runMonteCarlo(strategy, simulations, horizonDays) -> Uni of MonteCarloSimulation
    Runs backtest first to get historical values, then feeds to MonteCarloSimulator

BacktestSimulator (core engine)
  - Transaction cost modeling: 1% fee rate on rebalance turnover
  - Rebalancing triggers: initial allocation, strategy step rotation, calendar-based
    (monthly/quarterly/yearly), threshold-based (absolute or relative drift)
  - Daily portfolio value update with per-asset leverage multiplier
  - Records timestamps, portfolio values, benchmark values, rotation events, asset distribution

MonteCarloSimulator
  - Block bootstrapping with 5-day blocks for realistic return generation
  - Parallel execution of N simulations via parallel streams
  - Tracks final values, CAGRs, and max drawdowns across all paths
  - Computes P5/P50/P95 percentiles for all three distributions

PortfolioService
  - createOrUpdate(userId, name, assets) validates weights sum to 1.0 and persists
  - find(id) and listByUser(userId)

### 2.6 OptimismIndicators Module

QuadrantService
  - FRED data: PAYEMS (Non-farm Payrolls) for growth, PCEPILFE (Core PCE) for inflation
  - ROC calculation over configurable period (default 1 month)
  - Delta of ROC over momentum window (default 24 months)
  - Quadrant classification with recommended asset allocations
  - Famous historical event annotations (Oil Crisis 1973, Lehman 2008, COVID 2020, etc.)
  - Cache warmed at startup and daily at 01:00

ThreeYieldService
  - FRED data: T10YIE (inflation expectations), DFII20 (real 20Y yield), T10Y2Y (yield curve)
  - Composite: inflationExpectation = T10YIE - T10Y2Y
  - Moving average smoothing (default 5 periods)
  - Signal = whichever of (inflationExpectation, realYield, yieldCurve) is highest
  - Cache warmed at startup for smoothing periods 5, 10, 20

RatioIndicatorService
  - Uses Yahoo Finance simulated tickers: GLDSIM, USOILSIM, VTISIM, VIX
  - Resamples to monthly frequency, computes 7-month SMA and MoM change

### 2.7 OptimismStrategies Module

All strategy services share a pattern:
  1. Instantiate InvestmentStrategy implementation
  2. Build BacktestStrategy with allocations and leverage
  3. Call BacktestApplicationService.runBacktest() then runMonteCarlo()
  4. Wrap in BacktestResponseDTO with strategy description
  5. Cache for leverage values 1.0, 2.0, 3.0 (refreshed daily or on data events)

---

## 3. Entity and Data Models

### 3.1 JPA Entities (Persisted in H2)

User (table: users) - PanacheEntity with @UserDefinition
  Fields: id, username (unique), password (BCrypt), role (default "user"), createdAt, lastLogin
  OneToMany -> Favorite

Favorite (table: favorites) - PanacheEntity
  Fields: id, user (ManyToOne), symbol, addedAt
  Unique constraint: (user_id, symbol)

Watchlist (table: watchlist) - PanacheEntity
  Fields: id, user (ManyToOne), symbol, addedAt
  Unique constraint: (user_id, symbol)

Portfolio (table: portfolio) - PanacheEntity
  Fields: id, user (ManyToOne), symbol, addedAt
  Unique constraint: (user_id, symbol)

DailyCache (table: daily_cache) - PanacheEntity
  Fields: id, cacheDate, symbol, stockName, sector, subSector, price, peTtm, gfValue,
  valuation, gfScore, evaYield, moatScore, financialStrengthRank, profitabilityRank,
  growthRank, gfValueRank, momentumRank, qualityScore, momentumScore, valueScore,
  tags (List of FactorTag enum), status
  Unique constraint: (cache_date, symbol)

CustomPortfolio (table: custom_portfolios) - PanacheEntityBase
  Fields: id, userId, name, createdAt
  OneToMany -> PortfolioAsset (EAGER, cascade ALL, orphanRemoval)

PortfolioAsset (table: portfolio_asset) - PanacheEntityBase
  Fields: id, portfolio (ManyToOne), assetId (ticker), weight (BigDecimal), displayName

BacktestResult (table: backtest_result) - PanacheEntityBase
  Fields: id, portfolio (ManyToOne), cagr, volatility, maxDrawdown, timelineJson (TEXT), createdAt

### 3.2 Domain Models (Not Persisted)

StockMetrics (Screener entity - plain POJO)
  symbol, stockName, sector, subSector, price, peTtm, gfValue, valuation, gfScore, evaYield,
  status, moatScore, financialStrengthRank, profitabilityRank, growthRank, gfValueRank,
  momentumRank, qualityScore, momentumScore, valueScore
  tags: List of FactorTag enum values:
    HIGH_QUALITY, MEDIUM_QUALITY, LOW_QUALITY
    STRONG_MOMENTUM, MEDIUM_MOMENTUM, WEAK_MOMENTUM
    ATTRACTIVE_VALUE, FAIR_VALUE, POOR_VALUE

ScreenerStockMetrics (domain mirror of StockMetrics)
  Same fields but tags are List of String instead of enum

CompanyFinancialData (record - OptimismYahoo)
  symbol, shortName, country, ebit, ebitda, grossProfit, operatingMargin, taxRate,
  equity, debt, cash, marketCap, enterpriseValue, freeCashflow, stock52WeekChange,
  earningsGrowth, revenueGrowth, recommendationKey, currentRatio, beta, interestExpense,
  netIncome, price, totalRevenue, bookValue, sharesOutstanding, peTtm, sector, industry

ValuationData (OptimismValuation)
  symbol, stockName, freeCashFlow, calculatedPrice, status, tags
  Nested ValuationInputs: sector, subSector, price, marketCap, debt, cash, ebitda,
    netIncome, revenue, bookValue, shares, beta, taxRate, interestExpense, peTtm
  Nested ValuationDerivedMetrics: capitalInvested, nopat, roic, wacc, evaYield
  Nested ValuationScores: qualityScore, valueScore, momentumScore, profitabilityScore,
    financialStrengthScore, growthScore, moatScore, finalScore

ValuationDerivedMetrics (record)
  capitalInvested, nopat, roic, wacc, evaYield

StockData (Yahoo model)
  ticker, name, timestamps (List of Long - epoch seconds), values (List of Float),
  dividend, pe, roe

StockMetrics (Yahoo model - immutable)
  ticker, name, startValue, endValue, cagr, volatility, drawdown, sharpeRatio,
  recoveryRatio, dividend, pe, roe, timestamps, values

HistoricalPriceData (record)
  ticker, timestamps, values

BacktestStrategy
  initialCapital, accumulating, steps (List of StrategyStep), rebalanceFrequency
  (NONE/MONTHLY/QUARTERLY/YEARLY), rebalanceThreshold, isRelativeThreshold
  StrategyStep record: startDate, assets (List of AssetAllocation)
  AssetAllocation record: ticker, weight, leverage

BacktestParams
  initialCapital, accumulating, benchmarkTicker, steps, rebalanceFrequency,
  rebalanceThreshold, isRelativeThreshold

BacktestMetrics
  timestamps, values, benchmarkValues, rebalanceEvents, distribution, strategyHistory
  Computed: startValue, endValue, cagr, volatility, drawdown, sharpeRatio,
  recoveryRatio, totalReturn

MonteCarloSimulation (record)
  simulations, horizonDays, finalValues, cagrs, drawdowns
  Percentiles: p5/p50/p95 for values, cagrs, drawdowns
  Averages: meanCagr, meanDrawdown

BacktestResponseDTO (record)
  date, strategy (StrategyDescriptionDTO), timestamps, values, benchmarkValues,
  rotations, distribution, macroHistory, monteCarlo, cagr, drawdown, sharpeRatio, totalReturn

QuadrantPoint (record): date, deltaGrowth, deltaInflation, x, y, quadrant, action, eventName
ThreeYieldPoint (record): date, inflationExpectation, realYield, yieldCurve, signal, action
RatioPoint (record): date, ratioValue, average7, change, description
YieldHistoryPoint (record): date, seriesValues (Map of String to Double)

---

## 4. Authentication Flow

### 4.1 JWT Token Generation (AuthResource.login)
1. Client sends POST /api/auth/login with { username, password }
2. Server looks up User by username via Panache
3. BCrypt comparison via BcryptUtil.matches()
4. On success: update lastLogin, generate JWT with issuer "https://optimism.com",
   upn=username, groups=["USER"], claim userId, expiresIn=7200s
5. Signed with privateKey.pem (smallrye-jwt)
6. Response: token in body + httpOnly cookie "jwt" (24h max-age, path="/")

### 4.2 SPA Filter (SPAFilter.java - OptimismCore)
Vert.x route filter at priority 9.

Request pipeline:
1. PUBLIC_PATHS whitelist (/login, /api/auth/login, /api/auth/register) -> pass through
2. Static file extensions (.js, .css, .png, .svg, etc.) -> pass through
3. Token extraction: Authorization: Bearer header first, then "jwt" cookie fallback
4. Token validation: JWTParser.parse() -> verify "USER" group present
5. Unauthenticated + API path -> 401 + reroute to index.html
6. Unauthenticated + non-API -> reroute to index.html (SPA login)
7. Authenticated + API path -> pass through
8. Authenticated + SPA route -> reroute to index.html (client-side routing)

SPA Routes: /home, /login, /backtest, /strategy/threeyield, /strategy/harry-browne,
/strategy/almat100, /strategy/quadrant, /strategy/barbell-portfolio, /strategy/trendtimed,
/strategies/almat100-btcsim, /indicator/threeyield, /indicator/quadrant

### 4.3 User Entity Security
- @UserDefinition enables Quarkus JPA security
- @Username, @Password, @Roles map to DB columns
- BCrypt via BcryptUtil.bcryptHash() on registration
- Default role: "user"

---

## 5. Stock Screener Flow

### 5.1 Startup Sequence
1. Quarkus starts -> TickerLoader.onStart() fires asynchronously
2. Reads ticker file (default "tickers", ~416 symbols)
3. For each ticker: ScreenerService.getAllMetrics(symbol)
4. Cache check: MyCache.getOrLoadFromDb(symbol, today) -> memory -> daily_cache -> null
5. If miss: StockMetricsFetcher.fetchFreshMetrics(symbol) -> external API
6. Tags applied based on score thresholds
7. Result cached in Caffeine + persisted to daily_cache

### 5.2 Daily Refresh
TickerLoader at 01:00 daily via @Scheduled - same flow synchronously.

### 5.3 Three-Tier Fallback
Tier 1: Caffeine in-memory (MyCache)
Tier 2: H2 daily_cache table
Tier 3: External API (StockMetricsFetcher port)

---

## 6. Valuation Flow

### 6.1 Pipeline (ValuationApplicationService.evaluate)

Step 1: YahooCompanyFinancialAdapter.retrieve(symbol)
  Calls Yahoo v10/quoteSummary with 7 modules. Extracts 30+ financial data points.
  Computes: operatingMargin = EBIT/revenue, peTtm = price/trailingEps, taxRate = tax/beforeTax.

Step 2: InvestingBondYieldAdapter.get10YearYield(country)
  Scrapes Investing.com for sovereign bond yield. Returns decimal.

Step 3: ValuationCalculator.calculateDerivedMetrics
  Capital Invested, NOPAT, ROIC, WACC (CAPM), EVA Yield.

Step 4: ScoringService.scoreStock
  7 sub-scores (0-10), final weighted score, status classification,
  hybrid intrinsic price from 4 valuation methods.

---

## 7. Backtest Flow

### 7.1 Custom Portfolio Backtest (BacktestService)
1. Convert CustomPortfolio to BacktestStrategy
2. Fetch HistoricalPriceData via PriceDataProvider port
3. Run BacktestSimulator.run()
4. Persist BacktestResult

### 7.2 Advanced Simulation (BacktestApplicationService)
1. Build strategy from BacktestParams
2. Fetch price data in parallel
3. Run simulator
4. Return BacktestMetrics

### 7.3 BacktestSimulator Algorithm
Data prep: merge all timestamps, build per-ticker price maps, determine bounds.

Daily loop:
1. Find current StrategyStep via floorEntry
2. Check rebalance triggers (Initial, Rotation, Calendar, Threshold)
3. If rebalancing: compute targets, apply 1% transaction cost
4. Update portfolio value: daily return * leverage per asset
5. Record snapshot

### 7.4 Monte Carlo
- Block bootstrapping (5-day blocks) from historical returns
- N simulations in parallel (default 5000)
- Track final values, CAGRs, max drawdowns
- P5/P50/P95 percentile extraction

---

## 8. Indicator Flows

### 8.1 Quadrant Indicator (Gavekal-style)

Data sources (FRED):
  PAYEMS: Non-farm Payrolls (growth proxy)
  PCEPILFE: Core PCE Price Index (inflation proxy)

Calculation:
  ROC of each series over rocPeriod months (default 1)
  Delta of ROC over momentumPeriod months (default 24)

Quadrant classification:
  deltaGrowth >= 0, deltaInflation >= 0 -> "Inflationary Boom"
    -> Commodities, Gold, Cyclicals, Value/EM stocks
  deltaGrowth >= 0, deltaInflation < 0 -> "Deflationary Boom"
    -> Growth/Tech stocks, Long bonds, REITs
  deltaGrowth < 0, deltaInflation >= 0 -> "Inflationary Bust (Stagflation)"
    -> Cash / Short T-bills only
  deltaGrowth < 0, deltaInflation < 0 -> "Deflationary Bust"
    -> Long Treasuries (TLTSIM/EDV) + Cash

Output includes x,y coordinates for charting and famous historical event annotations.

### 8.2 Three Yield Indicator

Data sources (FRED):
  T10YIE: 10-Year Breakeven Inflation Rate
  DFII20: 20-Year Real Treasury Yield
  T10Y2Y: 10Y-2Y Yield Curve Spread

Calculation:
  inflationExpectation = T10YIE - T10Y2Y
  Apply moving average smoothing (configurable, default 5)
  Signal = whichever of (inflationExpectation, realYield, yieldCurve) is highest:
    Highest is inflationExpectation -> GOLD
    Highest is realYield -> BONDS
    Highest is yieldCurve -> EQUITIES

### 8.3 Ratio Indicators

Data: Yahoo Finance simulated tickers (GLDSIM, USOILSIM, VTISIM, VIX)

Endpoints compute:
  Gold/Oil: GLDSIM / USOILSIM monthly
  VTI/Gold: VTISIM / GLDSIM monthly
  VTI/Oil: VTISIM / USOILSIM monthly
  VIX: raw monthly with 7-month SMA

All resample to month-end, compute 7-period SMA and MoM change.

---

## 9. Strategy Flows

### 9.1 Common Architecture

InvestmentStrategy interface:
  getName(), getAction(), getExplanation()
  getRequiredAssetTickers(), getTradableAssets(), getBenchmarkTicker()
  getDailyAllocations(date, currentPrices, historicalPrices) -> Map of ticker to weight

### 9.2 Static Allocation Strategies

Harry Browne Permanent Portfolio:
  25% QQQSIM, 25% TLTSIM, 25% SHYSIM, 25% GLDSIM
  Yearly rebalance. Benchmark: VTISIM.

Barbell Portfolio:
  12.5% each: SHYSIM, XLKSIM, XLVSIM, XLPSIM, TLTSIM, GLDSIM, SBRSIM, KMLMSIM
  Leverage on XLK, XLP, XLV, TLT, GLD. SHY/SBR/KMLM at 1x.

ALMAT-100:
  ~16.67% each: KMLMSIM, SHYSIM, TLTSIM, QQQSIM, GLDSIM, SBRSIM
  100% relative threshold rebalance. Leverage on TLT, QQQ, GLD.

ALMAT-BTC:
  KMLM 20%, TLT 10%, others 14% each (SHY, QQQ, GLD, SBR, BTCSIM)
  Includes Bitcoin simulation ticker. Same leverage as ALMAT-100.

### 9.3 Signal-Based Strategies

Three Yield Tactical:
  100% rotation into GLDSIM/TLTSIM/QQQSIM based on ThreeYieldService signals.
  Signals applied with 1-day lag.

Quadrant Portfolio:
  100% rotation based on QuadrantService regime:
  Deflationary Boom -> QQQSIM, Inflationary Boom -> GLDSIM,
  Deflationary Bust -> TLTSIM, Stagflation -> SHYSIM.
  Signals with 1-day lag.

Macro Regime Trend:
  SMA-7 filter on VTISIM. Above -> risk-on (VTISIM), below -> risk-off (SHYSIM).
  Weekly rebalancing, quarterly BacktestStrategy frequency.

Trend-Timed Strategy:
  One-ETF rotation among TQQQ, TECL, UPRO, SQQQ, TLT, UVXY.
  Decision tree:
    SPY vs 200-day SMA ->
      Above: UVXY if RSI>70, TQQQ if tech beats KMLM, SQQQ if KMLM stronger
      Below: TECL/UPRO if RSI<30, SQQQ if KMLM stronger, TLT otherwise
  Benchmark: SPY.

---

## 10. Yahoo Finance Integration

### 10.1 YahooAuthService
  Cookie-based auth: GET fc.yahoo.com -> harvest cookies -> GET getcrumb
  20-minute cache with automatic refresh on expiry.

### 10.2 YahooFinanceClient (MicroProfile REST Client)
  Config key: "yahoo-finance"

  GET /v8/finance/chart/{symbol}
    Params: interval, region, period1, period2, crumb, cookie
    Returns chart data with timestamps and prices.

  GET /v7/finance/options/{symbol}
    Returns options chain with quote (dividend, EPS, book value).

  GET /v10/finance/quoteSummary/{symbol}
    Params: modules (comma-separated), crumb, cookie
    Returns: financialData, defaultKeyStatistics, incomeStatementHistory,
    balanceSheetHistory, summaryProfile, recommendationTrend.

### 10.3 YahooFinanceAdapter (implements StockDataSource)
  Fetches chart + ratio data in parallel.
  Handles null price interpolation (forward-fill).
  Supports accumulating mode (adjclose vs close).
  24-hour in-memory cache per ticker+config.
  Auto-retry on 401 by refreshing auth.

### 10.4 YahooCompanyFinancialAdapter (implements CompanyFinancialProvider)
  Fetches quoteSummary with 7 modules.
  Extracts 30+ fields into CompanyFinancialData record.

### 10.5 Simulated Tickers
  "-SIM" suffixed tickers (VTISIM, TLTSIM, GLDSIM, QQQSIM, SHYSIM, etc.)
  loaded via SimulatedDataLoader for backtesting purposes.

---

## 11. FRED Integration

### 11.1 FredDataService (implements EconomicDataGateway)
  Thin wrapper delegating to FredSeriesService.

### 11.2 FredSeriesService
  Fetches CSV from fred.stlouisfed.org/graph/fredgraph.csv?id={seriesId}
  In-memory cache: ConcurrentHashMap with 12-hour TTL.
  Parses CSV into TreeMap of LocalDate to Double.

### 11.3 HttpFredFetcherAdapter (implements SeriesFetcher)
  HTTP client with 3 retries and exponential backoff (1s, 2s, 4s).
  User-Agent: "OptimismFred/1.0"
  Timeouts: 10s connect, 15s request.

### 11.4 Port Interfaces
  SeriesFetcher: fetchSeriesCsv(seriesId) -> raw CSV string
  EconomicDataGateway: getSeriesData(seriesId) -> TreeMap of LocalDate to Double
  EconomicDataSource (Strategies module): same signature, bridges to Strategies layer

### 11.5 FredEconomicAdapter (Strategies module)
  Implements EconomicDataSource by delegating to EconomicDataGateway.

---

## 12. Investing.com Integration

### 12.1 InvestingBondYieldAdapter (implements SovereignBondYieldProvider)
  Scrapes Investing.com sovereign bond pages via Jsoup.
  Selector: [data-test='instrument-price-last']
  Parses percentage text, divides by 100 to get decimal.
  20-second timeout.

### 12.2 InvestingUrlResolver
  Maps country name to Investing.com URL.
  Special cases: "united-states" -> U.S. 10 Year Bond Yield,
  "united-kingdom" -> UK 10 Year Bond Yield,
  "luxembourg" -> France 10 Year Bond Yield (shared page).
  Generic: slugify(country) + "-10-year-bond-yield"
  Handles URL decoding, Unicode normalization.

### 12.3 SovereignBondYieldProvider Port
  Single method: get10YearYield(country) -> BigDecimal
  Consumed by ValuationApplicationService for CAPM risk-free rate.

---

## 13. Caching Architecture

### 13.1 Three-Tier Data Flow

Tier 1 - In-Memory (Caffeine / ConcurrentHashMap):
  MyCache: Quarkus CaffeineCache "mycache" for screener data
  FredSeriesService: ConcurrentHashMap with 12h TTL
  YahooFinanceAdapter: ConcurrentHashMap with 24h TTL
  Strategy services: ConcurrentHashMap keyed by leverage value
  QuadrantService/ThreeYieldService: ConcurrentHashMap with daily refresh

Tier 2 - Database (H2):
  daily_cache table: daily snapshots of screener StockMetrics
  Populated on each MyCache.putStockMetrics() call
  Loadable on startup via MyCache.loadFromDatabase()

Tier 3 - External APIs:
  Yahoo Finance: chart, options, quoteSummary
  FRED: CSV series data
  Investing.com: bond yield scraping

### 13.2 Cache Refresh Patterns
  Screener: startup + daily at 01:00
  FRED series: startup + daily at 01:00 (12h TTL)
  Indicators: startup + daily at 01:00
  Strategies: on SimulatedDataLoader.DataLoadedEvent + daily
  Yahoo auth: 20-minute auto-refresh

---

## 14. SPA Filter and Routing

### 14.1 Vert.x Route Filter (Priority 9)
Processes all HTTP requests before REST endpoints.

### 14.2 Public Paths (No Auth)
  /login, /api/auth/login, /api/auth/register

### 14.3 API Prefixes (Require Auth)
  /api/, /yield-strategy, /harry-browne

### 14.4 Static File Extensions (Pass Through)
  .js, .css, .png, .jpg, .jpeg, .gif, .svg, .ico, .woff, .woff2, .ttf, .eot, .json, .html

### 14.5 Token Extraction Order
  1. Authorization: Bearer {token} header
  2. jwt cookie (httpOnly, set during login)

---

## Appendix: Module Dependency Graph

`
OptimismCore (app entrypoint, SPAFilter, application.properties)
  +-- OptimismUser (auth, favorites, watchlists, portfolio)
  +-- OptimismScreener (stock screener, ticker loading, daily cache)
  |     +-- OptimismUser
  |     +-- OptimismValuation
  |           +-- OptimismFred
  |           +-- OptimismYahoo
  |           +-- OptimismInvesting
  |                 +-- OptimismFred
  +-- OptimismIndicators (quadrant, three-yield, ratio indicators)
  |     +-- OptimismFred
  |     +-- OptimismYahoo
  +-- OptimismStrategies (investment strategy backtests)
  |     +-- OptimismBacktest
  |     +-- OptimismIndicators
  |     +-- OptimismFred
  |     +-- OptimismYahoo
  +-- OptimismYahoo (Yahoo Finance client, stock data ports)
  |     +-- OptimismFred
  +-- OptimismBacktest (portfolio backtesting, Monte Carlo)
        +-- OptimismYahoo
        +-- OptimismIndicators
        +-- OptimismFred
`

OptimismFred: FRED economic data fetcher, lowest-level data adapter
OptimismGuru: EXCLUDED (commented out in root pom.xml)
OptimismInvesting: Investing.com bond yield scraping
