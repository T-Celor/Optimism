package com.optimism.guru.service;

import com.optimism.guru.domain.model.GuruStockData;
import com.optimism.guru.domain.service.GuruStockService;
import com.optimism.guru.entity.GuruFocusStockData;
import io.quarkus.cache.CacheResult;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class GuruFocusDataService {

    @Inject
    GuruStockService stockService;

    @CacheResult(cacheName = "guru-focus-cache")
    public GuruFocusStockData getStockData(String symbol) {
        System.out.println("[GuruFocusDataService] 🌐 Fetching fresh data for: " + symbol);
        GuruStockData domainData = stockService.getStockData(symbol);
        return mapToEntity(domainData);
    }

    private GuruFocusStockData mapToEntity(GuruStockData domain) {
        GuruFocusStockData entity = new GuruFocusStockData();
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
        return entity;
    }
}
