package com.optimism.backtest.domain.model;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "portfolio_asset")
public class PortfolioAsset extends PanacheEntityBase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    /**
     * Many assets belong to one custom portfolio.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "portfolio_id", nullable = false)
    public CustomPortfolio portfolio;

    /**
     * Identifier of the underlying asset – could be a ticker symbol, ISIN, etc.
     */
    @Column(name = "asset_id", nullable = false)
    public String assetId;

    /**
     * Desired weight in the portfolio (fraction of 1.0). Must be non‑null and >= 0.
     */
    @Column(name = "weight", nullable = false, precision = 12, scale = 6)
    public BigDecimal weight;

    /**
     * Optional display name for the asset.
     */
    @Column(name = "display_name")
    public String displayName;
}
