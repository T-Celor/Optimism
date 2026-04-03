package com.optimism.screener.infrastructure.adapter;

import com.optimism.screener.domain.model.ScreenerStockMetrics;
import com.optimism.screener.domain.port.StockMetricsFetcher;
import com.optimism.valuation.domain.model.ValuationData;
import com.optimism.valuation.domain.service.ValuationApplicationService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.math.BigDecimal;
import java.util.ArrayList; // Import ArrayList for tags initialization if needed

@ApplicationScoped
public class ValuationDataMetricsFetcher implements StockMetricsFetcher {

    @Inject
    ValuationApplicationService valuationDataService; // Inject the new service

    @Override
    public ScreenerStockMetrics fetchFreshMetrics(String symbol) {
        ValuationData data = valuationDataService.evaluate(symbol);

        ScreenerStockMetrics m = new ScreenerStockMetrics();
        m.symbol = symbol;
        m.stockName = data.stockName;
        m.sector = data.inputs.sector;
        m.subSector = data.inputs.subSector;

        // Map BigDecimal to Double for ScreenerStockMetrics
        m.price = data.inputs.price != null ? data.inputs.price.doubleValue() : null;
        m.gfValue = data.calculatedPrice != null ? data.calculatedPrice.doubleValue() : null; // Mapping calculatedPrice to gfValue
        m.valuation = data.calculatedPrice != null ? data.calculatedPrice.doubleValue() : null; // Mapping calculatedPrice to valuation
        m.peTtm = data.inputs.peTtm != null ? data.inputs.peTtm.doubleValue() : null;
        m.evaYield = data.derivedMetrics.evaYield != null ? data.derivedMetrics.evaYield.doubleValue() : null;

        // Scores and Ranks mapping (BigDecimal to Double/Integer)
        // Note: Ranks are typically integers, scores are doubles.
        // We're mapping BigDecimal scores to Integer ranks by rounding.
        m.qualityScore = data.scores.qualityScore != null ? data.scores.qualityScore.doubleValue() : null;
        m.valueScore = data.scores.valueScore != null ? data.scores.valueScore.doubleValue() : null;
        m.momentumScore = data.scores.momentumScore != null ? data.scores.momentumScore.doubleValue() : null;
        m.moatScore = data.scores.moatScore != null ? data.scores.moatScore.intValue() : null;
        
        // Map finalScore to gfScore (String)
        m.gfScore = data.scores.finalScore != null ? String.valueOf(data.scores.finalScore.setScale(0, BigDecimal.ROUND_HALF_UP).intValue()) : null;

        // Mapping scores to ranks by rounding to nearest integer
        m.financialStrengthRank = data.scores.financialStrengthScore != null ? data.scores.financialStrengthScore.setScale(0, BigDecimal.ROUND_HALF_UP).intValue() : null;
        m.profitabilityRank = data.scores.profitabilityScore != null ? data.scores.profitabilityScore.setScale(0, BigDecimal.ROUND_HALF_UP).intValue() : null;
        m.growthRank = data.scores.growthScore != null ? data.scores.growthScore.setScale(0, BigDecimal.ROUND_HALF_UP).intValue() : null;
        m.gfValueRank = data.scores.valueScore != null ? data.scores.valueScore.setScale(0, BigDecimal.ROUND_HALF_UP).intValue() : null; // Using valueScore for gfValueRank
        m.momentumRank = data.scores.momentumScore != null ? data.scores.momentumScore.setScale(0, BigDecimal.ROUND_HALF_UP).intValue() : null;

        m.status = data.status;
        // Map tags
        m.tags = data.tags != null ? new ArrayList<>(data.tags) : new ArrayList<>();

        return m;
    }
}
