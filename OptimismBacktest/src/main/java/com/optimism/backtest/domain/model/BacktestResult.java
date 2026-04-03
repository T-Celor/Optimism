package com.optimism.backtest.domain.model;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Persists a back‑test run for a custom portfolio.
 */
@Entity
@Table(name = "backtest_result")
public class BacktestResult extends PanacheEntityBase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "portfolio_id", nullable = false)
    public CustomPortfolio portfolio;

    @Column(name = "cagr", nullable = false, precision = 12, scale = 6)
    public BigDecimal cagr;

    @Column(name = "volatility", nullable = false, precision = 12, scale = 6)
    public BigDecimal volatility;

    @Column(name = "max_drawdown", nullable = false, precision = 12, scale = 6)
    public BigDecimal maxDrawdown;

    /**
     * JSON string representing a map<Date,String> of portfolio value over time.
     */
    @Column(name = "timeline_json", columnDefinition = "TEXT", nullable = false)
    public String timelineJson;

    @Column(name = "created_at", nullable = false, updatable = false)
    public Instant createdAt = Instant.now();
}
