package com.optimism.screener.domain.port;

import com.optimism.screener.domain.model.ScreenerStockMetrics;
import java.time.LocalDate;

public interface StockMetricsCache {
    ScreenerStockMetrics getCachedMetrics(String symbol, LocalDate date);
    void saveMetrics(String symbol, ScreenerStockMetrics metrics);
}
