# Data Model: Optimism Financial Analysis Platform

**Date**: 2026-06-24 | **Branch**: `001-financial-analysis-platform`

## Persisted Entities (H2 Database)

### User (table: `users`)

| Field | Type | Constraints | Description |
|-------|------|-------------|-------------|
| id | Long (PK) | Auto-generated | Primary key |
| username | String | Unique, not null | Login identifier |
| password | String | Not null | BCrypt-hashed password |
| role | String | Default "user" | Authorization role |
| createdAt | LocalDateTime | Auto-set on creation | Account creation timestamp |
| lastLogin | LocalDateTime | Updated on each login | Last successful login |

**Relationships**: One-to-many → Favorite, Watchlist, Portfolio

**Annotations**: `@UserDefinition`, `@Username`, `@Password`, `@Roles` (Quarkus JPA Security)

---

### Favorite (table: `favorites`)

| Field | Type | Constraints | Description |
|-------|------|-------------|-------------|
| id | Long (PK) | Auto-generated | Primary key |
| user | User (FK) | ManyToOne, not null | Owning user |
| symbol | String | Not null | Ticker symbol (e.g., "AAPL") |
| addedAt | LocalDateTime | Auto-set on creation | When favorited |

**Unique constraint**: (user_id, symbol)

---

### Watchlist (table: `watchlist`)

| Field | Type | Constraints | Description |
|-------|------|-------------|-------------|
| id | Long (PK) | Auto-generated | Primary key |
| user | User (FK) | ManyToOne, not null | Owning user |
| symbol | String | Not null | Ticker symbol |
| addedAt | LocalDateTime | Auto-set on creation | When added |

**Unique constraint**: (user_id, symbol)

---

### Portfolio (table: `portfolio`)

| Field | Type | Constraints | Description |
|-------|------|-------------|-------------|
| id | Long (PK) | Auto-generated | Primary key |
| user | User (FK) | ManyToOne, not null | Owning user |
| symbol | String | Not null | Ticker symbol |
| addedAt | LocalDateTime | Auto-set on creation | When added |

**Unique constraint**: (user_id, symbol)

---

### DailyCache (table: `daily_cache`)

| Field | Type | Constraints | Description |
|-------|------|-------------|-------------|
| id | Long (PK) | Auto-generated | Primary key |
| cacheDate | LocalDate | Not null | Snapshot date |
| symbol | String | Not null | Ticker symbol |
| stockName | String | | Company name |
| sector | String | | GICS sector |
| subSector | String | | GICS sub-sector |
| price | Double | | Current price |
| peTtm | Double | | Trailing P/E ratio |
| gfValue | Double | | GuruFocus intrinsic value |
| valuation | String | | Valuation status text |
| gfScore | Double | | GuruFocus composite score |
| evaYield | Double | | EVA yield percentage |
| moatScore | Double | | Moat strength score |
| financialStrengthRank | Double | | Financial strength rank |
| profitabilityRank | Double | | Profitability rank |
| growthRank | Double | | Growth rank |
| gfValueRank | Double | | Value rank |
| momentumRank | Double | | Momentum rank |
| qualityScore | Double | | Quality sub-score (0-10) |
| momentumScore | Double | | Momentum sub-score (0-10) |
| valueScore | Double | | Value sub-score (0-10) |
| tags | List\<String\> | | Factor tags (serialized) |
| status | String | | Stock status classification |

**Unique constraint**: (cache_date, symbol)

---

### CustomPortfolio (table: `custom_portfolios`)

| Field | Type | Constraints | Description |
|-------|------|-------------|-------------|
| id | Long (PK) | Auto-generated | Primary key |
| userId | Long | Not null | Owning user ID |
| name | String | Not null | Portfolio name |
| createdAt | LocalDateTime | Auto-set on creation | Creation timestamp |

**Relationships**: One-to-many → PortfolioAsset (EAGER, cascade ALL, orphanRemoval)

---

### PortfolioAsset (table: `portfolio_asset`)

| Field | Type | Constraints | Description |
|-------|------|-------------|-------------|
| id | Long (PK) | Auto-generated | Primary key |
| portfolio | CustomPortfolio (FK) | ManyToOne, not null | Owning portfolio |
| assetId | String | Not null | Ticker symbol |
| weight | BigDecimal | Not null | Allocation weight (0.0-1.0) |
| displayName | String | | Human-readable asset name |

---

### BacktestResult (table: `backtest_result`)

| Field | Type | Constraints | Description |
|-------|------|-------------|-------------|
| id | Long (PK) | Auto-generated | Primary key |
| portfolio | CustomPortfolio (FK) | ManyToOne, not null | Associated portfolio |
| cagr | Double | | Compound annual growth rate |
| volatility | Double | | Annualized volatility |
| maxDrawdown | Double | | Maximum drawdown percentage |
| timelineJson | String (TEXT) | | JSON-serialized timeline data |
| createdAt | LocalDateTime | Auto-set on creation | Computation timestamp |

---

## Domain Models (Not Persisted)

### StockMetrics (Screener)

Fields: symbol, stockName, sector, subSector, price, peTtm, gfValue, valuation, gfScore, evaYield, status, moatScore, financialStrengthRank, profitabilityRank, growthRank, gfValueRank, momentumRank, qualityScore, momentumScore, valueScore, tags (List\<FactorTag\>)

**FactorTag enum values**:
- Quality: HIGH_QUALITY, MEDIUM_QUALITY, LOW_QUALITY
- Momentum: STRONG_MOMENTUM, MEDIUM_MOMENTUM, WEAK_MOMENTUM
- Value: ATTRACTIVE_VALUE, FAIR_VALUE, POOR_VALUE

---

### CompanyFinancialData (record — Yahoo)

Fields: symbol, shortName, country, ebit, ebitda, grossProfit, operatingMargin, taxRate, equity, debt, cash, marketCap, enterpriseValue, freeCashflow, stock52WeekChange, earningsGrowth, revenueGrowth, recommendationKey, currentRatio, beta, interestExpense, netIncome, price, totalRevenue, bookValue, sharesOutstanding, peTtm, sector, industry

---

### ValuationData

Fields: symbol, stockName, freeCashFlow, calculatedPrice, status, tags

Nested records:
- **ValuationInputs**: sector, subSector, price, marketCap, debt, cash, ebitda, netIncome, revenue, bookValue, shares, beta, taxRate, interestExpense, peTtm
- **ValuationDerivedMetrics**: capitalInvested, nopat, roic, wacc, evaYield
- **ValuationScores**: qualityScore, valueScore, momentumScore, profitabilityScore, financialStrengthScore, growthScore, moatScore, finalScore

---

### BacktestStrategy

Fields: initialCapital, accumulating, steps (List\<StrategyStep\>), rebalanceFrequency (NONE/MONTHLY/QUARTERLY/YEARLY), rebalanceThreshold, isRelativeThreshold

Nested records:
- **StrategyStep**: startDate, assets (List\<AssetAllocation\>)
- **AssetAllocation**: ticker, weight, leverage

---

### BacktestMetrics

Fields: timestamps, values, benchmarkValues, rebalanceEvents, distribution, strategyHistory

Computed: startValue, endValue, cagr, volatility, drawdown, sharpeRatio, recoveryRatio, totalReturn

---

### MonteCarloSimulation (record)

Fields: simulations, horizonDays, finalValues, cagrs, drawdowns

Percentiles: p5/p50/p95 for values, cagrs, drawdowns

Averages: meanCagr, meanDrawdown

---

### QuadrantPoint (record)

Fields: date, deltaGrowth, deltaInflation, x, y, quadrant, action, eventName

---

### ThreeYieldPoint (record)

Fields: date, inflationExpectation, realYield, yieldCurve, signal, action

---

### RatioPoint (record)

Fields: date, ratioValue, average7, change, description

---

## Entity Relationships

```text
User ──1:N──> Favorite
User ──1:N──> Watchlist
User ──1:N──> Portfolio
CustomPortfolio ──1:N──> PortfolioAsset
CustomPortfolio ──1:N──> BacktestResult
```

DailyCache is keyed by (cacheDate, symbol) and not related to User — it's a system-wide daily snapshot.
