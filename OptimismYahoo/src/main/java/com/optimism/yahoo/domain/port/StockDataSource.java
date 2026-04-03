package com.optimism.yahoo.domain.port;

import com.optimism.yahoo.domain.model.StockData;
import io.smallrye.mutiny.Uni;

import java.time.LocalDate;

public interface StockDataSource {

    Uni<StockData> getStockData(String ticker, boolean accumulating, LocalDate startDate, LocalDate endDate);
    
    default Uni<StockData> getStockData(String ticker, boolean accumulating) {
        return getStockData(ticker, accumulating, LocalDate.now().minusYears(200), LocalDate.now());
    }
}
