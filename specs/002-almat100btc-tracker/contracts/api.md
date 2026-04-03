# API Contracts: ALMAT100BTC Portfolio Tracker & Fund Management

**Date**: 2026-06-24 | **Branch**: `002-almat100btc-tracker`
**Format**: JSON (all responses)

## Authentication

All endpoints require standard session authentication via `Authorization: Bearer <token>` or `jwt` cookie.

---

### GET /api/almat-fund/summary

Returns the current summary status of the ALMAT100BTC fund.

**Response 200**:
```json
{
  "totalAssetsValue": 11500.50,
  "cashBalance": 1500.50,
  "sharesOutstanding": 10000.00,
  "navPerShare": 1.15,
  "assetAllocations": [
    {
      "symbol": "QQQSIM",
      "displayName": "3x Nasdaq-100 (QQQ)",
      "targetWeight": 0.14,
      "currentWeight": 0.15,
      "marketValue": 1725.00,
      "leverage": 3.0
    },
    {
      "symbol": "BTCSIM",
      "displayName": "Bitcoin (BTCSIM)",
      "targetWeight": 0.14,
      "currentWeight": 0.13,
      "marketValue": 1495.00,
      "leverage": 1.0
    }
  ]
}
```

---

### GET /api/almat-fund/transactions

Retrieves the user's historical fund transactions.

**Response 200**:
```json
[
  {
    "id": 1,
    "timestamp": "2026-06-24T12:00:00",
    "amount": 10000.00,
    "shares": 10000.00,
    "type": "DEPOSIT",
    "navPerShare": 1.00
  }
]
```

---

### POST /api/almat-fund/transactions

Records a new deposit or withdrawal.

**Request**:
```json
{
  "amount": 5000.00,
  "type": "DEPOSIT"
}
```

**Response 201**:
```json
{
  "id": 2,
  "timestamp": "2026-06-24T22:00:00",
  "amount": 5000.00,
  "shares": 4347.82,
  "type": "DEPOSIT",
  "navPerShare": 1.15
}
```

**Response 400**: `{ "error": "Insufficient fund value for withdrawal" }`

---

### GET /api/almat-fund/history

Retrieves historical series of NAV per share and assets.

**Response 200**:
```json
[
  {
    "date": "2026-06-20",
    "navPerShare": 1.00,
    "totalValue": 10000.00
  },
  {
    "date": "2026-06-24",
    "navPerShare": 1.15,
    "totalValue": 11500.50
  }
]
```
