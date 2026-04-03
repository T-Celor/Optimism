package com.optimism.backtest.infrastructure.rest.dto;

import com.optimism.backtest.domain.model.PortfolioAsset;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

/**
 * DTO for creating/updating a portfolio.
 */
public class PortfolioDTO {
    public Long userId;
    public String name;
    public List<AssetDTO> assets;

    // Helper to convert to entity list (used in RestResource)
    public java.util.List<PortfolioAsset> toAssets() {
        return assets.stream()
                .map(a -> {
                    PortfolioAsset pa = new PortfolioAsset();
                    pa.assetId = a.assetId;
                    pa.weight = a.weight;
                    // The 'portfolio' field will be set when the CustomPortfolio is persisted
                    return pa;
                })
                .collect(Collectors.toList());
    }
}

/** Asset information within a portfolio */
class AssetDTO {
    public String assetId; // ticker or identifier
    public BigDecimal weight; // fraction of total (must sum to 1)
}

/** Request payload for back‑test execution */
class BacktestRequest {
    public String startDate; // ISO date e.g., "2023-01-01"
    public String endDate;   // ISO date e.g., "2023-12-31"
}

/** Response after optimisation */
class OptimizationResponse {
    public String method;
    public BigDecimal expectedReturn;
    public BigDecimal volatility;
    public BigDecimal sharpeRatio;
    public java.util.Map<String, BigDecimal> weights;
    public String createdAt;
}

/** Simple comparison result placeholder */
class ComparisonResult {
    public java.util.Map<String, Object> customPortfolioMetrics;
    public java.util.Map<String, Object> benchmarkMetrics;
}