package com.optimism.backtest.domain.port;

import com.optimism.backtest.domain.model.HistoricalPriceData;
import io.smallrye.mutiny.Uni;

import java.time.LocalDate;

public interface PriceDataProvider {
    Uni<HistoricalPriceData> getPriceData(String ticker, boolean accumulating, LocalDate startDate, LocalDate endDate);
}
