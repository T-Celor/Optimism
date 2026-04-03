package com.optimism.screener.infrastructure.adapter;

import com.optimism.screener.domain.cache.MyCache;
import com.optimism.screener.domain.model.ScreenerStockMetrics;
import com.optimism.screener.domain.port.StockMetricsCache;
import com.optimism.screener.domain.entity.StockMetrics;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.time.LocalDate;
import java.util.ArrayList;

@ApplicationScoped
public class MyCacheMetricsAdapter implements StockMetricsCache {

    @Inject
    MyCache cache;

    @Override
    public ScreenerStockMetrics getCachedMetrics(String symbol, LocalDate date) {
        StockMetrics cached = cache.getOrLoadFromDb(symbol, date);
        if (cached == null) return null;
        return mapToDomain(cached);
    }

    @Override
    public void saveMetrics(String symbol, ScreenerStockMetrics metrics) {
        cache.putStockMetrics(symbol, mapToEntity(metrics));
    }

    private ScreenerStockMetrics mapToDomain(StockMetrics entity) {
        ScreenerStockMetrics m = new ScreenerStockMetrics();
        m.symbol = entity.symbol;
        m.stockName = entity.stockName;
        m.sector = entity.sector;
        m.subSector = entity.subSector;
        m.price = entity.price;
        m.gfValue = entity.gfValue;
        m.valuation = entity.valuation;
        m.peTtm = entity.peTtm;
        m.evaYield = entity.evaYield;
        m.gfScore = entity.gfScore;
        m.financialStrengthRank = entity.financialStrengthRank;
        m.profitabilityRank = entity.profitabilityRank;
        m.growthRank = entity.growthRank;
        m.gfValueRank = entity.gfValueRank;
        m.momentumRank = entity.momentumRank;
        m.qualityScore = entity.qualityScore;
        m.momentumScore = entity.momentumScore;
        m.valueScore = entity.valueScore;
        m.moatScore = entity.moatScore;
        m.status = entity.status;
        m.tags = new ArrayList<>(entity.tags.stream().map(Enum::name).toList());
        return m;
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
}
