package com.optimism.screener.domain.service;

import com.optimism.screener.domain.model.ScreenerStockMetrics;
import com.optimism.screener.domain.port.StockMetricsCache;
import com.optimism.screener.domain.port.StockMetricsFetcher;
import com.optimism.screener.domain.entity.StockMetrics;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.time.LocalDate;
import java.util.ArrayList;

@ApplicationScoped
public class ScreenerService {

    @Inject
    StockMetricsCache cache;

    @Inject
    StockMetricsFetcher fetcher;

    public StockMetrics getAllMetrics(String symbol) {
        ScreenerStockMetrics domain = this.getStockMetrics(symbol);
        return mapToEntity(domain);
    }

    private StockMetrics mapToEntity(ScreenerStockMetrics domain) {
        StockMetrics entity = new StockMetrics();
        entity.symbol = domain.symbol;
        entity.stockName = domain.stockName;
        entity.sector = domain.sector;
        entity.subSector = domain.subSector;
        entity.price = domain.price;
        entity.gfValue = domain.gfValue;
        entity.valuation = domain.valuation;
        entity.peTtm = domain.peTtm;
        entity.evaYield = domain.evaYield;
        entity.gfScore = domain.gfScore;
        entity.financialStrengthRank = domain.financialStrengthRank;
        entity.profitabilityRank = domain.profitabilityRank;
        entity.growthRank = domain.growthRank;
        entity.gfValueRank = domain.gfValueRank;
        entity.momentumRank = domain.momentumRank;
        entity.qualityScore = domain.qualityScore;
        entity.momentumScore = domain.momentumScore;
        entity.valueScore = domain.valueScore;
        entity.moatScore = domain.moatScore;
        entity.status = domain.status;

        entity.tags.clear();
        for (String tagName : domain.tags) {
            try {
                entity.tags.add(StockMetrics.FactorTag.valueOf(tagName));
            } catch (IllegalArgumentException ignored) {}
        }
        return entity;
    }

    public ScreenerStockMetrics getStockMetrics(String symbol) {
        ScreenerStockMetrics cached = cache.getCachedMetrics(symbol, LocalDate.now());
        if (cached != null) {
            return cached;
        }

        ScreenerStockMetrics metrics = fetcher.fetchFreshMetrics(symbol);
        applyTags(metrics);

        cache.saveMetrics(symbol, metrics);
        return metrics;
    }

    private void applyTags(ScreenerStockMetrics m) {
        m.tags = new ArrayList<>();
        if (m.qualityScore != null) {
            if (m.qualityScore >= 8.0) m.tags.add("HIGH_QUALITY");
            else if (m.qualityScore >= 6.0) m.tags.add("MEDIUM_QUALITY");
            else m.tags.add("LOW_QUALITY");
        }

        if (m.momentumScore != null) {
            if (m.momentumScore >= 8) m.tags.add("STRONG_MOMENTUM");
            else if (m.momentumScore >= 6) m.tags.add("MEDIUM_MOMENTUM");
            else m.tags.add("WEAK_MOMENTUM");
        }

        if (m.valueScore != null) {
            if (m.valueScore >= 8) m.tags.add("ATTRACTIVE_VALUE");
            else if (m.valueScore >= 6) m.tags.add("FAIR_VALUE");
            else m.tags.add("POOR_VALUE");
        }
    }
}
