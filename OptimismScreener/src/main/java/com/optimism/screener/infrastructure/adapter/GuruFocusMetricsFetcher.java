//package com.optimism.screener.infrastructure.adapter;
//
//import com.optimism.guru.entity.GuruFocusStockData;
//import com.optimism.guru.service.GuruFocusDataService;
//import com.optimism.screener.domain.model.ScreenerStockMetrics;
//import com.optimism.screener.domain.port.StockMetricsFetcher;
//import jakarta.enterprise.context.ApplicationScoped;
//import jakarta.inject.Inject;
//
//@ApplicationScoped
//public class GuruFocusMetricsFetcher implements StockMetricsFetcher {
//
//    @Inject
//    GuruFocusDataService guruDataService;
//
//    @Override
//    public ScreenerStockMetrics fetchFreshMetrics(String symbol) {
//        GuruFocusStockData data = guruDataService.getStockData(symbol);
//
//        ScreenerStockMetrics m = new ScreenerStockMetrics();
//        m.symbol = symbol;
//        m.stockName = data.stockName;
//        m.sector = data.sector;
//        m.subSector = data.subSector;
//        m.price = data.price;
//        m.gfValue = data.gfValue;
//        m.valuation = data.valuation;
//        m.peTtm = data.peTtm;
//        m.evaYield = data.evaYield;
//        m.gfScore = data.gfScore;
//        m.financialStrengthRank = data.financialStrengthRank;
//        m.profitabilityRank = data.profitabilityRank;
//        m.growthRank = data.growthRank;
//        m.gfValueRank = data.gfValueRank;
//        m.momentumRank = data.momentumRank;
//        m.qualityScore = data.qualityScore;
//        m.momentumScore = data.momentumScore;
//        m.valueScore = data.valueScore;
//        m.moatScore = data.moatScore;
//        m.status = data.status;
//
//        return m;
//    }
//}
