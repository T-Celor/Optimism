# Feature Specification: ALMAT100BTC Portfolio Tracker & Fund Management

**Feature Branch**: `002-almat100btc-tracker`

**Created**: 2026-06-24

**Status**: Draft

**Input**: User description: "Now based on this, generate a new autonomus module a react one, do it with speckit and pick functionality from the module here but adapt it to be full react. So what i want is a way to have effecient portfolio tracking of the ALMAT100BTC, so i need to be able to generate the portfolio with his data, all metada needed etc etc, it should be simple but like a platform fund management only for this one. Do a front very very simple an pure."

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Portfolio Dashboard and Weight Tracking (Priority: P1)

An investor wants to view the current status of the ALMAT100BTC fund portfolio. The system displays the target assets and their current weights (Managed Futures 20%, Short-Term Treasuries 14%, Long-Term Bonds 10%, Nasdaq-100 14%, Gold 14%, Energy Royalties 14%, Bitcoin 14%), highlights the leveraged components, and presents a breakdown of the assets. The user can see the current total value, cache state, and metadata details.

**Why this priority**: Core value proposition — users must be able to see the assets and allocations of their fund at any point in time.

**Independent Test**: Access the portfolio tracker, verify that all 7 assets are listed with their correct target weights, and ensure that the leveraged assets (Long-Term Bonds, Nasdaq-100, Gold) are clearly demarcated.

**Acceptance Scenarios**:
1. **Given** the user is authenticated, **When** they load the portfolio dashboard, **Then** they see a list of the 7 assets with their target allocations (KMLM 20%, SHY 14%, TLT 10%, QQQ 14%, Gold 14%, SBR 14%, BTC 14%) and their respective leverage factors (3x for TLT, QQQ, Gold; 1x for others).
2. **Given** asset prices have updated, **When** the dashboard updates, **Then** it calculates the dynamic current weights and displays the deviation from the target weights.

---

### User Story 2 - Transaction Management and NAV Tracking (Priority: P1)

An investor acts as a fund manager and records transactions (deposits and withdrawals) for the ALMAT100BTC fund. The system calculates the Net Asset Value (NAV) per share based on total assets and shares outstanding, handles fractional shares, and displays a historical chart of the fund's NAV over time.

**Why this priority**: Essential for a fund management platform — tracks capital inflows/outflows and measures performance on a per-share basis.

**Independent Test**: Add a deposit of $10,000 to the fund, check that the total assets and shares outstanding increase proportionally, and verify that the NAV per share remains constant immediately after the deposit.

**Acceptance Scenarios**:
1. **Given** the fund has an initial NAV of $1.00 per share with 10,000 shares outstanding, **When** a user deposits $5,000, **Then** the system creates 5,000 new shares and records the deposit transaction.
2. **Given** a history of transactions exists, **When** the user views the performance tab, **Then** the system renders a line chart of the historical NAV per share and total fund assets.

---

### User Story 3 - Strategy Simulation (Priority: P2)

An investor wants to run a historical backtest or Monte Carlo simulation on the ALMAT100BTC portfolio directly from the tracking page. The user can specify custom leverage factors (e.g. 1x, 2x, 3x) and see the simulated return metrics, risk profiles, and probability distributions.

**Why this priority**: Enables the investor to evaluate potential future performance and risk parameters of the tracked fund under different leverage scenarios.

**Independent Test**: Choose 2x leverage for the strategy simulation, run the test, and verify that the results include CAGR, Max Drawdown, and Sharpe Ratio.

**Acceptance Scenarios**:
1. **Given** the user is on the simulation tab, **When** they select a leverage factor and click "Simulate", **Then** the system displays the backtest growth curve compared to the benchmark (VTI).
2. **Given** a simulation is complete, **When** the user checks the risk breakdown, **Then** the system displays the P5/P50/P95 percentile paths from the Monte Carlo simulation.

---

### Edge Cases

- **What happens when an asset has no price data?** The system falls back to the most recent daily snapshot or cached price, displaying a warning indicator that prices are stale.
- **What happens when the fund is initialized with zero capital?** The system defaults to an initial NAV of $1.00 per share and blocks withdrawal requests until a deposit is recorded.
- **What happens when a withdrawal exceeds the available cash/assets?** The system rejects the transaction with a validation error indicating insufficient fund value.
- **What happens when leverage factor is set outside of 1.0x to 3.0x range?** The simulation engine clamps or rejects the inputs with a validation message.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The system MUST define and display the target asset allocation of the ALMAT100BTC strategy (Managed Futures, Short-Term Treasuries, Long-Term Bonds, Nasdaq-100, Gold, Energy Royalties, Bitcoin).
- **FR-002**: The system MUST support recording transactions (Deposits and Withdrawals) with timestamp, cash amount, and transaction type.
- **FR-003**: The system MUST calculate the fund's Net Asset Value (NAV) per share dynamically: `NAV = Total Portfolio Value / Shares Outstanding`.
- **FR-004**: The system MUST track and persist historical portfolio valuations and shares outstanding to build a historical series of NAV per share.
- **FR-005**: The user interface MUST provide a responsive dashboard featuring current allocations, a NAV performance line chart, transaction history, and an input form for adding new transactions.
- **FR-006**: The system MUST support strategy simulations (backtests and Monte Carlo) for the ALMAT100BTC portfolio with configurable leverage.

### Key Entities

- **Fund**: Represents the managed portfolio, tracking the current cash balance, shares outstanding, and total assets value.
- **Transaction**: Records capital flows into and out of the fund, including type (Deposit/Withdrawal), amount, shares issued/redeemed, NAV per share, and date.
- **Daily Performance Snapshot**: Records the date, total portfolio value, shares outstanding, and NAV per share for historical charting.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: The portfolio tracking dashboard loads and displays all current assets, weights, and value metrics in under 2 seconds.
- **SC-002**: Fund transactions are processed and the updated NAV per share is calculated and displayed within 500ms of form submission.
- **SC-003**: Strategy simulation returns full backtest data and Monte Carlo paths within 5 seconds of the user triggering the request.
- **SC-004**: The historical NAV chart updates automatically to reflect any newly recorded transactions.

## Assumptions

- The module will integrate with the existing backend endpoints for running backtests and retrieving asset metrics.
- User authentication and access control will follow the existing JWT cookie or authorization header mechanism.
- The portfolio asset prices are fetched from the existing three-tier fallback data sources (Caffeine cache, H2 daily cache, and external APIs).
- Standalone React code execution is supported through modern browser standard capabilities.
