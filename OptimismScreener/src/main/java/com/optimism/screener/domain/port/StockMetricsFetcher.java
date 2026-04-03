package com.optimism.screener.domain.port;

import com.optimism.screener.domain.model.ScreenerStockMetrics;

public interface StockMetricsFetcher {
    ScreenerStockMetrics fetchFreshMetrics(String symbol);
}
