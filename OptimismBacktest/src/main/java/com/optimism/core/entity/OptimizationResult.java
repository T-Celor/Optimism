package com.optimism.core.entity;

import com.optimism.backtest.domain.model.CustomPortfolio;
import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Represents the result of a portfolio optimisation run.
 * Stores the optimal weights, expected return, volatility and Sharpe ratio.
 */
@Entity
@Table(name = "optimization_result")
public class OptimizationResult extends PanacheEntityBase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "portfolio_id", nullable = false)
    public CustomPortfolio portfolio;

    /**
     * Optimisation method used – e.g. "MAX_SHARPE" or "MIN_VOL".
     */
    @Column(name = "method", nullable = false)
    public String method;

    @Column(name = "expected_return", nullable = false, precision = 12, scale = 6)
    public BigDecimal expectedReturn;

    @Column(name = "volatility", nullable = false, precision = 12, scale = 6)
    public BigDecimal volatility;

    @Column(name = "sharpe_ratio", nullable = false, precision = 12, scale = 6)
    public BigDecimal sharpeRatio;

    /**
     * JSON representation of the weight map (assetId -> weight).
     */
    @Column(name = "weights_json", columnDefinition = "TEXT", nullable = false)
    public String weightsJson;

    @Column(name = "created_at", nullable = false, updatable = false)
    public Instant createdAt = Instant.now();
}
