package com.optimism.backtest.infrastructure.adapter;

import com.optimism.backtest.domain.model.HistoricalPriceData;
import com.optimism.backtest.domain.port.PriceDataProvider;
import com.optimism.yahoo.domain.model.StockData;
import com.optimism.yahoo.domain.port.StockDataSource;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.time.LocalDate;
import java.util.List;

@ApplicationScoped
public class YahooPriceDataProvider implements PriceDataProvider {

    @Inject
    StockDataSource stockDataSource;

    @Override
    public Uni<HistoricalPriceData> getPriceData(String ticker, boolean accumulating, LocalDate startDate, LocalDate endDate) {
        return stockDataSource.getStockData(ticker, accumulating, startDate, endDate)
                .map(this::convertToHistoricalPriceData);
    }

    private HistoricalPriceData convertToHistoricalPriceData(StockData stockData) {
        if (stockData == null) return null;
        return new HistoricalPriceData(
            stockData.getTicker(),
            stockData.getTimestamps(),
            stockData.getValues()
        );
    }
}
