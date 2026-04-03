# API Contracts: Optimism Financial Analysis Platform

**Date**: 2026-06-24 | **Branch**: `001-financial-analysis-platform`
**Format**: JSON (all responses) | **Versioning**: Additive-only evolution

## Authentication

All endpoints except `/api/auth/*` require authentication via `Authorization: Bearer <token>` header or `jwt` cookie.

---

### POST /api/auth/register

**Request**:
```json
{
  "username": "string (required, unique)",
  "password": "string (required)"
}
```

**Response 201**:
```json
{
  "message": "User created successfully",
  "userId": 1
}
```

**Response 409**: `{ "error": "Username already exists" }`

---

### POST /api/auth/login

**Request**:
```json
{
  "username": "string",
  "password": "string"
}
```

**Response 200**:
```json
{
  "userId": 1,
  "username": "string",
  "token": "string (JWT, 2h expiry)",
  "message": "Login successful"
}
```

**Response 401**: `{ "error": "Invalid credentials" }`

---

## Stock Screening & Valuation

### GET /valuation/{symbol}

**Response 200**:
```json
{
  "symbol": "AAPL",
  "stockName": "Apple Inc.",
  "inputs": {
    "sector": "Technology",
    "subSector": "Consumer Electronics",
    "price": 195.50,
    "marketCap": 3000000000000,
    "debt": 110000000000,
    "cash": 60000000000,
    "ebitda": 120000000000,
    "netIncome": 95000000000,
    "revenue": 390000000000,
    "bookValue": 4.00,
    "shares": 15300000000,
    "beta": 1.2,
    "taxRate": 0.15,
    "interestExpense": 3000000000,
    "peTtm": 31.5
  },
  "derivedMetrics": {
    "capitalInvested": 150000000000,
    "nopat": 102000000000,
    "roic": 0.68,
    "wacc": 0.095,
    "evaYield": 0.585
  },
  "scores": {
    "qualityScore": 8.5,
    "valueScore": 4.2,
    "momentumScore": 7.8,
    "profitabilityScore": 9.1,
    "financialStrengthScore": 7.5,
    "growthScore": 6.9,
    "moatScore": 8.0,
    "finalScore": 7.4
  },
  "status": "QUALITY_COMPOUNDER",
  "calculatedPrice": 215.00,
  "tags": ["HIGH_QUALITY", "STRONG_MOMENTUM", "FAIR_VALUE"]
}
```

---

### GET /api/stocks?symbols=X,Y

**Response 200**:
```json
[
  {
    "symbol": "AAPL",
    "stockName": "Apple Inc.",
    "sector": "Technology",
    "price": 195.50,
    "peTtm": 31.5,
    "gfValue": 210.00,
    "valuation": "Fair Value",
    "gfScore": 7.4,
    "evaYield": 0.585,
    "moatScore": 8.0,
    "financialStrengthRank": 7.5,
    "profitabilityRank": 9.1,
    "growthRank": 6.9,
    "gfValueRank": 4.2,
    "momentumRank": 7.8,
    "qualityScore": 8.5,
    "momentumScore": 7.8,
    "valueScore": 4.2,
    "tags": ["HIGH_QUALITY", "STRONG_MOMENTUM", "FAIR_VALUE"],
    "status": "QUALITY_COMPOUNDER"
  }
]
```

---

### GET /api/stocks/cached

**Response 200**: Array of StockMetrics (same schema as above).

---

### GET /api/stocks/db/{date}

**Response 200**: Array of StockMetrics for the specified date.

**Response 404**: `{ "error": "No data found for date {date}" }`

---

### POST /api/stocks/reload/{symbol}

**Response 200**: `{ "message": "Ticker {symbol} evicted and re-fetched" }`

---

## Portfolio Backtesting

### POST /api/backtest

**Request**:
```json
{
  "userId": 1,
  "name": "My Portfolio",
  "assets": [
    { "assetId": "QQQ", "weight": 0.6, "displayName": "Invesco QQQ" },
    { "assetId": "TLT", "weight": 0.4, "displayName": "iShares 20+ Year Treasury" }
  ]
}
```

**Validation**: Weights must sum to 1.0 (±0.001 tolerance).

**Response 201**:
```json
{
  "id": 1,
  "name": "My Portfolio",
  "assets": [...],
  "createdAt": "2026-06-24T12:00:00Z"
}
```

**Response 400**: `{ "error": "Portfolio weights must sum to 1.0" }`

---

### POST /api/backtest/{id}/backtest

**Request**:
```json
{
  "startDate": "2020-01-01",
  "endDate": "2025-01-01"
}
```

**Response 200**:
```json
{
  "timestamps": ["2020-01-02", "2020-01-03", ...],
  "values": [100000, 100250, ...],
  "benchmarkValues": [100000, 100180, ...],
  "rebalanceEvents": [
    { "date": "2020-02-01", "type": "MONTHLY", "details": "..." }
  ],
  "distribution": [
    { "date": "2020-01-02", "QQQ": 0.6, "TLT": 0.4 }
  ],
  "metrics": {
    "startValue": 100000,
    "endValue": 180000,
    "cagr": 0.125,
    "volatility": 0.15,
    "maxDrawdown": -0.22,
    "sharpeRatio": 0.83,
    "totalReturn": 0.80
  }
}
```

---

### POST /api/backtest/monte-carlo?simulations=5000

**Request**: BacktestStrategy JSON body.

**Response 200**:
```json
{
  "simulations": 5000,
  "horizonDays": 1825,
  "percentiles": {
    "finalValues": { "p5": 120000, "p50": 185000, "p95": 280000 },
    "cagrs": { "p5": 0.04, "p50": 0.125, "p95": 0.22 },
    "drawdowns": { "p5": -0.35, "p50": -0.18, "p95": -0.08 }
  },
  "averages": {
    "meanCagr": 0.13,
    "meanDrawdown": -0.19
  }
}
```

---

## Pre-Built Strategies

### GET /api/strategies/{name}?leverage=1.0

**Strategy names**: `harry-browne`, `barbell`, `almat100`, `three-yield`, `quadrant`, `macro-regime`, `trend-timed`

**Response 200**:
```json
{
  "strategy": "Harry Browne Permanent Portfolio",
  "description": "Equal-weight allocation across stocks, bonds, gold, and cash...",
  "leverage": 1.0,
  "timestamps": [...],
  "values": [...],
  "benchmarkValues": [...],
  "rotationEvents": [...],
  "distribution": [...],
  "monteCarlo": {
    "percentiles": { ... },
    "averages": { ... }
  },
  "metrics": {
    "cagr": 0.08,
    "volatility": 0.10,
    "maxDrawdown": -0.12,
    "sharpeRatio": 0.80,
    "totalReturn": 0.48
  }
}
```

---

## Macro Indicators

### GET /api/indicators/quadrant?roc=1&momentum=24

**Response 200**:
```json
{
  "history": [
    {
      "date": "2024-01-01",
      "deltaGrowth": 0.5,
      "deltaInflation": -0.2,
      "quadrant": "Deflationary Boom",
      "action": "Buy Bonds",
      "eventName": null
    }
  ],
  "current": {
    "date": "2026-06-24",
    "deltaGrowth": 0.3,
    "deltaInflation": 0.1,
    "quadrant": "Inflationary Boom",
    "action": "Buy Commodities"
  }
}
```

---

### GET /api/indicators/three-yield?smoothing=5

**Response 200**:
```json
{
  "history": [
    {
      "date": "2024-01-01",
      "inflationExpectation": 2.3,
      "realYield": 1.8,
      "yieldCurve": -0.5,
      "signal": "GOLD",
      "action": "Defensive"
    }
  ],
  "current": {
    "signal": "EQUITIES",
    "action": "Offensive"
  }
}
```

---

### GET /api/indicators/ratios/{name}

**Ratio names**: `gold-oil`, `vti-gold`, `vti-oil`, `vix`

**Response 200**:
```json
{
  "history": [
    {
      "date": "2024-01-01",
      "ratioValue": 25.5,
      "average7": 24.8,
      "change": 0.7,
      "description": "Gold/Oil Ratio"
    }
  ]
}
```

---

## User Lists (Favorites, Watchlists, Portfolio)

### GET /api/favorites/user/{userId}

**Response 200**:
```json
[
  { "id": 1, "symbol": "AAPL", "addedAt": "2026-06-24T12:00:00Z" }
]
```

---

### POST /api/favorites/user/{userId}

**Request**: `{ "symbol": "AAPL" }`

**Response 201**: `{ "id": 1, "symbol": "AAPL", "addedAt": "..." }`

**Response 409**: `{ "error": "Symbol already in favorites" }`

---

### DELETE /api/favorites/user/{userId}/{symbol}

**Response 200**: `{ "message": "Favorite removed" }`

---

## Error Response Format

All error responses follow:
```json
{
  "error": "Human-readable error message"
}
```

**Status codes used**: 200 (OK), 201 (Created), 400 (Bad Request), 401 (Unauthorized), 404 (Not Found), 409 (Conflict), 500 (Internal Server Error)
