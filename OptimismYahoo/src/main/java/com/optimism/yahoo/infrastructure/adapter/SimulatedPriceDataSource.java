package com.optimism.yahoo.infrastructure.adapter;

import com.optimism.yahoo.domain.model.StockData;
import com.optimism.yahoo.domain.port.StockDataSource;
import com.optimism.yahoo.infrastructure.persistence.SimulatedHistoricalData;
import com.optimism.yahoo.infrastructure.persistence.SimulatedHistoricalDataRepository;
import io.smallrye.mutiny.Uni;
import io.smallrye.mutiny.infrastructure.Infrastructure;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.*;

@ApplicationScoped
public class SimulatedPriceDataSource implements StockDataSource {

    @Inject
    SimulatedHistoricalDataRepository repository;

    @Override
    public Uni<StockData> getStockData(String ticker, boolean accumulating, LocalDate startDate, LocalDate endDate) {
        return Uni.createFrom().item(() -> {
                    List<SimulatedHistoricalData> list = Collections.emptyList();
                    try {
                        // findByTickerAndDateRange now has @Transactional to handle the Hibernate session properly
                        list = repository.findByTickerAndDateRange(ticker, startDate, endDate);
                    } catch (Exception e) {
                        System.err.println("Error fetching simulated data for ticker " + ticker + ": " + e.getMessage());
                    }
                    return list;
                })
                .runSubscriptionOn(Infrastructure.getDefaultWorkerPool())
                .map(list -> convertToStockData(ticker, list));
    }

    private StockData convertToStockData(String ticker, List<SimulatedHistoricalData> list) {
        if (list == null || list.isEmpty()) {
            return new StockData(ticker, ticker + " (Simulated)", Collections.emptyList(), Collections.emptyList(), 0, 0, 0);
        }

        List<Long> timestamps = new ArrayList<>();
        List<Float> values = new ArrayList<>();
        float currentValue = 100.0f;

        LocalDate firstDate = null;
        for (SimulatedHistoricalData data : list) {
            if (data != null && data.getDate() != null) {
                firstDate = data.getDate();
                break;
            }
        }

        if (firstDate == null) {
            return new StockData(ticker, ticker + " (Simulated)", Collections.emptyList(), Collections.emptyList(), 0, 0, 0);
        }

        timestamps.add(firstDate.minusDays(1).atStartOfDay(ZoneOffset.UTC).toEpochSecond());
        values.add(currentValue);

        for (SimulatedHistoricalData sim : list) {
            if (sim == null || sim.getDate() == null) continue;
            currentValue *= sim.getDailyPerformanceChange();
            timestamps.add(sim.getDate().atStartOfDay(ZoneOffset.UTC).toEpochSecond());
            values.add(currentValue);
        }

        return new StockData(ticker, ticker + " (Simulated)", timestamps, values, 0, 0, 0);
    }
}
