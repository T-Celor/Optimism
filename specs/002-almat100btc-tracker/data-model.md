# Data Model: ALMAT100BTC Portfolio Tracker & Fund Management

**Date**: 2026-06-24 | **Branch**: `002-almat100btc-tracker`

## Persisted Entities (H2 Database)

### AlmatFundTransaction (table: `almat_fund_transactions`)

| Field | Type | Constraints | Description |
|-------|------|-------------|-------------|
| id | Long (PK) | Auto-generated | Primary key |
| user | User (FK) | ManyToOne, not null | User executing transaction |
| timestamp | LocalDateTime | Not null | Date/time of execution |
| amount | BigDecimal | Not null | Cash amount (positive = deposit, negative = withdrawal) |
| shares | BigDecimal | Not null | Shares minted or burned |
| type | String | Not null | Type of transaction ("DEPOSIT", "WITHDRAWAL") |
| navPerShare | BigDecimal | Not null | Net Asset Value (NAV) per share at transaction time |

**Relationships**: Many-to-One → User

---

## Domain Models (Not Persisted)

### AlmatFundSummary

Tracks the current snapshot metrics of the fund.

| Field | Type | Description |
|-------|------|-------------|
| totalAssetsValue | BigDecimal | Sum of Cash Balance and current valuation of all portfolio assets |
| cashBalance | BigDecimal | Uninvested cash balance in the fund |
| sharesOutstanding | BigDecimal | Total number of fund shares currently held by users |
| navPerShare | BigDecimal | Calculated price per share (`totalAssetsValue / sharesOutstanding`) |
| assetAllocations | List<AssetAllocDetail> | Detailed breakdown of targets, current values, and weights per asset |

### AssetAllocDetail

| Field | Type | Description |
|-------|------|-------------|
| symbol | String | Ticker symbol (e.g. QQQSIM) |
| displayName | String | User friendly asset name |
| targetWeight | Double | Expected allocation percentage |
| currentWeight | Double | Dynamic weight based on current price |
| marketValue | BigDecimal | Current asset value in USD |
| leverage | Double | Applied leverage multiplier |

---

## Entity Relationships

```text
User ──1:N──> AlmatFundTransaction
```
