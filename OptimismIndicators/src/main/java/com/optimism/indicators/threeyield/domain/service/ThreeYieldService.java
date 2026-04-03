package com.optimism.indicators.threeyield.domain.service;

import com.optimism.fred.domain.port.EconomicDataGateway;
import com.optimism.indicators.threeyield.domain.model.ThreeYieldPoint;
import io.quarkus.runtime.StartupEvent;
import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@ApplicationScoped
public class ThreeYieldService {

    private static final Logger LOG = LoggerFactory.getLogger(ThreeYieldService.class);

    public record ThreeYieldWarmedEvent() {}

    @Inject
    EconomicDataGateway gateway;

    @Inject
    Event<ThreeYieldWarmedEvent> warmedEvent;

    private static final String SERIES_INFLATION = "T10YIE";
    private static final String SERIES_REAL_YIELD = "DFII20";
    private static final String SERIES_YIELD_CURVE = "T10Y2Y";

    private final Map<Integer, List<ThreeYieldPoint>> cache = new ConcurrentHashMap<>();
    private LocalDate cacheDate;

    public void onDataLoaded(@Observes StartupEvent ev) {
        LOG.info("ThreeYieldService - Data loaded, warming cache...");
        reloadCache();
        warmedEvent.fire(new ThreeYieldWarmedEvent());
    }

    @Scheduled(cron = "0 0 1 * * ?")
    public synchronized void reloadCache() {
        if (cacheDate != null && cacheDate.equals(LocalDate.now())) return;

        LOG.info("ThreeYieldService - Sequential cache warming start...");
        cache.clear();
        cacheDate = LocalDate.now();
        try {
            cache.put(5, calculate(5));
            cache.put(10, calculate(10));
            cache.put(20, calculate(20));
            LOG.info("ThreeYieldService - Cache warmed successfully.");
        } catch (Exception e) {
            LOG.error("ThreeYieldService - Failed to warm cache", e);
            cacheDate = null;
        }
    }

    public List<ThreeYieldPoint> calculateCached(int smoothingPeriod) {
        if (cacheDate == null || !cacheDate.equals(LocalDate.now())) {
            reloadCache();
        }
        return cache.computeIfAbsent(smoothingPeriod, this::calculate);
    }

    public List<ThreeYieldPoint> calculate(int smoothingPeriod) {
        TreeMap<LocalDate, Double> inflationRaw = gateway.getSeriesData(SERIES_INFLATION);
        TreeMap<LocalDate, Double> realYieldRaw = gateway.getSeriesData(SERIES_REAL_YIELD);
        TreeMap<LocalDate, Double> yieldCurveRaw = gateway.getSeriesData(SERIES_YIELD_CURVE);

        if (inflationRaw == null || realYieldRaw == null || yieldCurveRaw == null) {
            return Collections.emptyList();
        }

        Set<LocalDate> allDates = new TreeSet<>(inflationRaw.keySet());
        allDates.retainAll(realYieldRaw.keySet());
        allDates.retainAll(yieldCurveRaw.keySet());

        List<ThreeYieldPoint> rawPoints = new ArrayList<>();
        for (LocalDate date : allDates) {
            rawPoints.add(new ThreeYieldPoint(
                date.toString(),
                inflationRaw.get(date) - yieldCurveRaw.get(date), // T10YIE - T10Y2Y
                realYieldRaw.get(date),
                yieldCurveRaw.get(date),
                null,
                null
            ));
        }

        List<ThreeYieldPoint> smoothed = applyMovingAverage(rawPoints, smoothingPeriod);
        
        List<ThreeYieldPoint> results = new ArrayList<>();
        for (ThreeYieldPoint p : smoothed) {
            double r = p.inflationExpectation();
            double g = p.realYield();
            double b = p.yieldCurve();
            
            double max = Math.max(r, Math.max(g, b));
            String signal, action;
            if (max == r) {
                signal = "GOLD";
                action = "Inflation Outpacing Curve → Gold";
            } else if (max == g) {
                signal = "BONDS";
                action = "Real Yields Dominant → Bonds";
            } else {
                signal = "EQUITIES";
                action = "Curve Dominant → Equities";
            }
            
            results.add(new ThreeYieldPoint(p.date(), r, g, b, signal, action));
        }

        Collections.reverse(results);
        return results;
    }

    private List<ThreeYieldPoint> applyMovingAverage(List<ThreeYieldPoint> raw, int period) {
        List<ThreeYieldPoint> smoothed = new ArrayList<>();
        for (int i = 0; i < raw.size(); i++) {
            if (i < period - 1) {
                smoothed.add(raw.get(i));
                continue;
            }
            double sI = 0, sR = 0, sS = 0;
            for (int j = i - period + 1; j <= i; j++) {
                sI += raw.get(j).inflationExpectation();
                sR += raw.get(j).realYield();
                sS += raw.get(j).yieldCurve();
            }
            smoothed.add(new ThreeYieldPoint(
                raw.get(i).date(),
                sI / period,
                sR / period,
                sS / period,
                null,
                null
            ));
        }
        return smoothed;
    }
}
