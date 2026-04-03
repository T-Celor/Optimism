# Quickstart: Optimism Financial Analysis Platform

**Date**: 2026-06-24 | **Branch**: `001-financial-analysis-platform`

## Prerequisites

- Java 25 (JDK)
- No external database server required (H2 file-based)
- Network access for Yahoo Finance, FRED, and Investing.com APIs

## Build & Run

```bash
# Full build + unit tests
./mvnw clean test

# Dev mode (live reload, port 8080)
./mvnw quarkus:dev

# Package (quarkus-app/ directory)
./mvnw package

# Run packaged app
java -jar target/quarkus-app/quarkus-run.jar
```

**Windows**: Use `mvnw.cmd` instead of `./mvnw`.

## Validation Scenarios

### 1. Authentication Flow

```bash
# Login (returns JWT token + sets cookie)
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"testuser","password":"testpass"}'

# Use token for authenticated request
curl http://localhost:8080/api/stocks/cached \
  -H "Authorization: Bearer <token>"
```

**Expected**: Login returns `{ userId, username, token, message }`. Authenticated requests return 200. Unauthenticated requests to protected endpoints return 401.

---

### 2. Stock Valuation

```bash
# Get full valuation for a stock
curl http://localhost:8080/valuation/AAPL \
  -H "Authorization: Bearer <token>"
```

**Expected**: Response includes `inputs` (price, marketCap, etc.), `derivedMetrics` (roic, wacc, evaYield), `scores` (7 sub-scores + finalScore), `status`, and `calculatedPrice`.

---

### 3. Stock Screener

```bash
# Get stock metrics for specific tickers
curl "http://localhost:8080/api/stocks?symbols=WEC,AAPL" \
  -H "Authorization: Bearer <token>"

# Get all cached stocks
curl http://localhost:8080/api/stocks/cached \
  -H "Authorization: Bearer <token>"

# Get historical daily snapshot
curl http://localhost:8080/api/stocks/db/2026-06-20 \
  -H "Authorization: Bearer <token>"
```

**Expected**: Stock metrics include sector, price, P/E, scores, tags (HIGH_QUALITY, ATTRACTIVE_VALUE, etc.), and status classification.

---

### 4. Portfolio Backtest

```bash
# Create custom portfolio
curl -X POST http://localhost:8080/api/backtest \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"userId":1,"name":"My Portfolio","assets":[{"assetId":"QQQ","weight":0.6},{"assetId":"TLT","weight":0.4}]}'

# Run backtest
curl -X POST http://localhost:8080/api/backtest/1/backtest \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"startDate":"2020-01-01","endDate":"2025-01-01"}'

# Monte Carlo simulation
curl -X POST "http://localhost:8080/api/backtest/monte-carlo?simulations=5000" \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"initialCapital":100000,"steps":[{"startDate":"2020-01-01","assets":[{"ticker":"QQQ","weight":0.6,"leverage":1.0},{"ticker":"TLT","weight":0.4,"leverage":1.0}]}]}'
```

**Expected**: Backtest returns timestamps, portfolio values, benchmark values, metrics (CAGR, volatility, drawdown, Sharpe). Monte Carlo returns P5/P50/P95 distributions.

---

### 5. Pre-Built Strategies

```bash
# Harry Browne Permanent Portfolio
curl "http://localhost:8080/api/strategies/harry-browne?leverage=1.0" \
  -H "Authorization: Bearer <token>"

# ALMAT-100 with 2x leverage
curl "http://localhost:8080/api/strategies/almat100?leverage=2.0" \
  -H "Authorization: Bearer <token>"
```

**Expected**: Returns strategy description, portfolio values, benchmark, rotation events, Monte Carlo results, and summary metrics.

---

### 6. Macro Indicators

```bash
# Quadrant indicator
curl "http://localhost:8080/api/indicators/quadrant?roc=1&momentum=24" \
  -H "Authorization: Bearer <token>"

# Three Yield indicator
curl "http://localhost:8080/api/indicators/three-yield?smoothing=5" \
  -H "Authorization: Bearer <token>"

# Ratio indicators
curl "http://localhost:8080/api/indicators/ratios/gold-oil" \
  -H "Authorization: Bearer <token>"
```

**Expected**: Quadrant returns history with quadrant classifications + current regime. Three Yield returns history with signals (GOLD/BONDS/EQUITIES). Ratios return monthly values with 7-month SMA.

---

### 7. User Lists

```bash
# Add favorite
curl -X POST http://localhost:8080/api/favorites/user/1 \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"symbol":"AAPL"}'

# Get favorites
curl http://localhost:8080/api/favorites/user/1 \
  -H "Authorization: Bearer <token>"

# Remove favorite
curl -X DELETE http://localhost:8080/api/favorites/user/1/AAPL \
  -H "Authorization: Bearer <token>"
```

**Expected**: CRUD operations return appropriate status codes. Favorites are scoped to the authenticated user.

---

## Test Configuration

For fast tests with minimal ticker loading:

```properties
# In test application.properties
app.ticker.file=src/main/resources/tickers-test
app.ticker.enabled=true
```

This loads only 1 ticker (WEC) instead of 416, reducing startup time from minutes to seconds.

## Key Endpoints Summary

| Endpoint | Method | Auth | Description |
|----------|--------|------|-------------|
| `/api/auth/login` | POST | No | Login, get JWT |
| `/api/auth/register` | POST | No | Register new user |
| `/valuation/{symbol}` | GET | Yes | Full stock valuation |
| `/api/stocks?symbols=X,Y` | GET | Yes | Stock metrics lookup |
| `/api/stocks/cached` | GET | Yes | All cached stocks |
| `/api/stocks/db/{date}` | GET | Yes | Daily snapshot |
| `/api/backtest` | POST | Yes | Create portfolio |
| `/api/backtest/{id}/backtest` | POST | Yes | Run backtest |
| `/api/backtest/monte-carlo` | POST | Yes | Monte Carlo simulation |
| `/api/strategies/{name}` | GET | Yes | Pre-built strategy |
| `/api/indicators/quadrant` | GET | Yes | Quadrant indicator |
| `/api/indicators/three-yield` | GET | Yes | Three Yield indicator |
| `/api/indicators/ratios/{name}` | GET | Yes | Ratio indicators |
| `/api/favorites/user/{id}` | GET/POST/DELETE | Yes | User favorites |
| `/api/watchlist/user/{id}` | GET/POST/DELETE | Yes | User watchlist |
