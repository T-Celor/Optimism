package com.optimism.indicators.ratio.domain.service;

import com.optimism.indicators.ratio.domain.model.RatioPoint;
import com.optimism.yahoo.domain.model.StockData;
import com.optimism.yahoo.domain.port.StockDataSource;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.*;

@ApplicationScoped
public class RatioIndicatorService {

    private static final Logger LOG = LoggerFactory.getLogger(RatioIndicatorService.class);

    @Inject
    StockDataSource stockDataSource;

    private static final String GOLD_TICKER = "GLDSIM";
    private static final String OIL_TICKER = "USOILSIM";
    private static final String VTI_TICKER = "VTISIM";
    private static final String VIX_TICKER = "VIX";

    public Uni<List<RatioPoint>> getGoldOilRatio() {
        return calculateRatio(GOLD_TICKER, OIL_TICKER, "Gold/Oil Ratio");
    }

    public Uni<List<RatioPoint>> getVtiGoldRatio() {
        return calculateRatio(VTI_TICKER, GOLD_TICKER, "VTI/Gold Ratio");
    }

    public Uni<List<RatioPoint>> getVtiOilRatio() {
        return calculateRatio(VTI_TICKER, OIL_TICKER, "VTI/Oil Ratio");
    }

    public Uni<List<RatioPoint>> getVixData() {
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusYears(100);

        return stockDataSource.getStockData(VIX_TICKER, true, start, end)
                .map(data -> {
                    if (data == null || data.getTimestamps() == null || data.getTimestamps().isEmpty()) {
                        LOG.warn("Missing data for ticker: {}", VIX_TICKER);
                        return Collections.<RatioPoint>emptyList();
                    }

                    TreeMap<LocalDate, Float> monthlyMap = toMonthlyMap(data);
                    List<LocalDate> dates = new ArrayList<>(monthlyMap.keySet());
                    List<Double> values = new ArrayList<>();
                    for (LocalDate date : dates) {
                        values.add((double) monthlyMap.get(date));
                    }

                    List<RatioPoint> points = new ArrayList<>();
                    for (int i = 0; i < values.size(); i++) {
                        double value = values.get(i);
                        double avg7 = calculateSMA(values, i, 7);
                        double change = (i == 0) ? 0 : ((value / values.get(i - 1)) - 1) * 100;
                        points.add(new RatioPoint(dates.get(i).toString(), value, avg7, change, "VIX Index"));
                    }

                    Collections.reverse(points);
                    return points;
                });
    }

    private Uni<List<RatioPoint>> calculateRatio(String tickerA, String tickerB, String description) {
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusYears(100);

        return Uni.combine().all().unis(
                stockDataSource.getStockData(tickerA, true, start, end),
                stockDataSource.getStockData(tickerB, true, start, end)
        ).asTuple().map(tuple -> {
            StockData dataA = tuple.getItem1();
            StockData dataB = tuple.getItem2();

            if (dataA == null || dataB == null || dataA.getTimestamps() == null || dataA.getTimestamps().isEmpty() || dataB.getTimestamps() == null || dataB.getTimestamps().isEmpty()) {
                LOG.warn("Missing data for ratio: {} or {}", tickerA, tickerB);
                return Collections.<RatioPoint>emptyList();
            }

            // Resample to monthly (end of month)
            TreeMap<LocalDate, Float> mapA = toMonthlyMap(dataA);
            TreeMap<LocalDate, Float> mapB = toMonthlyMap(dataB);

            Set<LocalDate> commonDates = new TreeSet<>(mapA.keySet());
            commonDates.retainAll(mapB.keySet());

            List<LocalDate> dates = new ArrayList<>(commonDates);
            List<Double> ratios = new ArrayList<>();
            for (LocalDate date : dates) {
                ratios.add((double) (mapA.get(date) / mapB.get(date)));
            }

            List<RatioPoint> points = new ArrayList<>();
            for (int i = 0; i < ratios.size(); i++) {
                double ratio = ratios.get(i);
                double avg7 = calculateSMA(ratios, i, 7);
                double change = (i == 0) ? 0 : ((ratio / ratios.get(i - 1)) - 1) * 100;
                
                points.add(new RatioPoint(dates.get(i).toString(), ratio, avg7, change, description));
            }

            Collections.reverse(points);
            return points;
        });
    }

    private double calculateSMA(List<Double> data, int index, int period) {
        if (index < period - 1) return 0.0;
        double sum = 0;
        for (int i = index; i > index - period; i--) {
            sum += data.get(i);
        }
        return sum / period;
    }

    private TreeMap<LocalDate, Float> toMonthlyMap(StockData data) {
        TreeMap<LocalDate, Float> monthly = new TreeMap<>();
        for (int i = 0; i < data.getTimestamps().size(); i++) {
            LocalDate date = Instant.ofEpochSecond(data.getTimestamps().get(i)).atZone(ZoneOffset.UTC).toLocalDate();
            LocalDate monthKey = date.withDayOfMonth(date.lengthOfMonth());
            // We keep the last value of the month
            monthly.put(monthKey, data.getValues().get(i));
        }
        return monthly;
    }
}
