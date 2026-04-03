/*
  Flyway migration to create tables for the custom portfolio feature.
  Generated based on JPA entities: CustomPortfolio, PortfolioAsset, OptimizationResult, BacktestResult.
*/
CREATE TABLE custom_portfolio (
    id                BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id           BIGINT NOT NULL,
    name              VARCHAR(255) NOT NULL,
    created_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE portfolio_asset (
    id                BIGINT PRIMARY KEY AUTO_INCREMENT,
    portfolio_id      BIGINT NOT NULL,
    asset_id          VARCHAR(64) NOT NULL,
    weight            DECIMAL(12,6) NOT NULL,
    display_name      VARCHAR(255),
    CONSTRAINT fk_portfolio_asset_portfolio FOREIGN KEY (portfolio_id) REFERENCES custom_portfolio(id) ON DELETE CASCADE
);

CREATE TABLE optimization_result (
    id                BIGINT PRIMARY KEY AUTO_INCREMENT,
    portfolio_id      BIGINT NOT NULL,
    method            VARCHAR(64) NOT NULL,
    expected_return   DECIMAL(12,6) NOT NULL,
    volatility        DECIMAL(12,6) NOT NULL,
    sharpe_ratio      DECIMAL(12,6) NOT NULL,
    weights_json      TEXT NOT NULL,
    created_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_opt_result_portfolio FOREIGN KEY (portfolio_id) REFERENCES custom_portfolio(id) ON DELETE CASCADE
);

CREATE TABLE backtest_result (
    id                BIGINT PRIMARY KEY AUTO_INCREMENT,
    portfolio_id      BIGINT NOT NULL,
    cagr              DECIMAL(12,6) NOT NULL,
    volatility        DECIMAL(12,6) NOT NULL,
    max_drawdown      DECIMAL(12,6) NOT NULL,
    timeline_json     TEXT NOT NULL,
    created_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_backtest_result_portfolio FOREIGN KEY (portfolio_id) REFERENCES custom_portfolio(id) ON DELETE CASCADE
);
