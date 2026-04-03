package com.optimism.yahoo.infrastructure.adapter;

import com.optimism.yahoo.domain.model.StockData;
import com.optimism.yahoo.domain.port.StockDataSource;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Default;
import jakarta.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.*;

import jakarta.enterprise.inject.Alternative;
import jakarta.annotation.Priority;

@Alternative
@Priority(1)
@Default
@ApplicationScoped
public class MergedStockDataSource implements StockDataSource {

    private static final Logger LOG = LoggerFactory.getLogger(MergedStockDataSource.class);

    @Inject
    YahooFinanceAdapter yahooAdapter;

    @Inject
    SimulatedPriceDataSource simulatedAdapter;

    public Uni<StockData> getStockData(String ticker, boolean accumulating, LocalDate startDate, LocalDate endDate) {
        String baseTicker = ticker.endsWith("SIM") ? ticker.substring(0, ticker.length() - 3) : ticker;
        
        return Uni.combine().all().unis(
            simulatedAdapter.getStockData(ticker, accumulating, startDate, endDate),
            yahooAdapter.getStockData(baseTicker, accumulating, startDate, endDate)
        ).asTuple().map(tuple -> {
            StockData sim = tuple.getItem1();
            StockData live = tuple.getItem2();
            return merge(ticker, sim, live);
        });
    }

    private StockData merge(String ticker, StockData sim, StockData live) {
        if (sim == null) return live;
        if (live == null) return sim;

        TreeMap<LocalDate, Float> performanceRatios = new TreeMap<>();
        
        // Use simulation data as base ratios
        for (int i = 1; i < sim.getValues().size(); i++) {
            LocalDate date = LocalDate.ofInstant(java.time.Instant.ofEpochSecond(sim.getTimestamps().get(i)), ZoneOffset.UTC);
            float prev = sim.getValues().get(i - 1);
            float curr = sim.getValues().get(i);
            if (prev > 0) performanceRatios.put(date, curr / prev);
        }

        // Add live ratios if they don't overlap or if they are more recent
        for (int i = 1; i < live.getValues().size(); i++) {
            LocalDate date = LocalDate.ofInstant(java.time.Instant.ofEpochSecond(live.getTimestamps().get(i)), ZoneOffset.UTC);
            float prev = live.getValues().get(i - 1);
            float curr = live.getValues().get(i);
            if (prev > 0 && !performanceRatios.containsKey(date)) {
                performanceRatios.put(date, curr / prev);
            }
        }

        if (performanceRatios.isEmpty()) return null;

        List<Long> finalTimestamps = new ArrayList<>();
        List<Float> finalValues = new ArrayList<>();
        float currentValue = 100.0f;

        LocalDate firstDataDate = performanceRatios.firstKey();
        finalTimestamps.add(firstDataDate.minusDays(1).atStartOfDay(ZoneOffset.UTC).toEpochSecond());
        finalValues.add(currentValue);

        for (Map.Entry<LocalDate, Float> entry : performanceRatios.entrySet()) {
            currentValue *= entry.getValue();
            finalTimestamps.add(entry.getKey().atStartOfDay(ZoneOffset.UTC).toEpochSecond());
            finalValues.add(currentValue);
        }

        return new StockData(ticker, live.getName(), finalTimestamps, finalValues, live.getDividend(), live.getPe(), live.getRoe());
    }
}
