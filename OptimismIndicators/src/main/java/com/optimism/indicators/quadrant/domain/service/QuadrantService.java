package com.optimism.indicators.quadrant.domain.service;

import com.optimism.fred.domain.port.EconomicDataGateway;
import com.optimism.indicators.quadrant.domain.model.QuadrantPoint;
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
public class QuadrantService {

    private static final Logger LOG = LoggerFactory.getLogger(QuadrantService.class);

    public record QuadrantWarmedEvent() {}

    @Inject
    EconomicDataGateway gateway;

    @Inject
    Event<QuadrantWarmedEvent> warmedEvent;

    private static final String GROWTH_SERIES = "PAYEMS"; // Non-farm Payrolls
    private static final String INFLATION_SERIES = "PCEPILFE"; // Core PCE

    private final Map<String, List<QuadrantPoint>> cache = new ConcurrentHashMap<>();
    private LocalDate cacheDate;

    public void onDataLoaded(@Observes StartupEvent ev) {
        LOG.info("QuadrantService - Data loaded, warming cache...");
        reloadCache();
        warmedEvent.fire(new QuadrantWarmedEvent());
    }

    @Scheduled(cron = "0 0 1 * * ?")
    public synchronized void reloadCache() {
        if (cacheDate != null && cacheDate.equals(LocalDate.now())) return;

        LOG.info("QuadrantService - Cache warming start...");
        cache.clear();
        cacheDate = LocalDate.now();
        try {
            cache.put("Quadrant/1-24", calculateMatrix(1, 24));
            LOG.info("QuadrantService - Cache warmed successfully.");
        } catch (Exception e) {
            LOG.error("QuadrantService - Failed to warm cache", e);
            cacheDate = null;
        }
    }

    public List<QuadrantPoint> calculateMatrixCached() {
        return calculateMatrixCached(1, 24);
    }

    public List<QuadrantPoint> calculateMatrixCached(int rocPeriod, int momentumPeriod) {
        if (cacheDate == null || !cacheDate.equals(LocalDate.now())) {
            reloadCache();
        }
        String key = rocPeriod + "-" + momentumPeriod;
        return cache.computeIfAbsent(key, k -> calculateMatrix(rocPeriod, momentumPeriod));
    }

    private static final Map<LocalDate, String> FAMOUS_EVENTS = new HashMap<>() {{
        put(LocalDate.of(1973, 10, 1), "Oil Crisis");
        put(LocalDate.of(1979, 7, 1), "Volcker Tightening");
        put(LocalDate.of(1987, 10, 1), "Black Monday");
        put(LocalDate.of(1994, 2, 1), "Bond Massacre");
        put(LocalDate.of(1998, 8, 1), "LTCM Crisis");
        put(LocalDate.of(2000, 3, 1), "Dot-com Peak");
        put(LocalDate.of(2001, 9, 1), "9/11 Attacks");
        put(LocalDate.of(2008, 9, 1), "Lehman Collapse");
        put(LocalDate.of(2011, 8, 1), "US Credit Downgrade");
        put(LocalDate.of(2013, 5, 1), "Taper Tantrum");
        put(LocalDate.of(2015, 12, 1), "First Fed Hike");
        put(LocalDate.of(2020, 3, 1), "COVID Crash");
        put(LocalDate.of(2022, 6, 1), "Peak Inflation");
        put(LocalDate.of(2023, 3, 1), "SVB Collapse");
    }};

    public List<QuadrantPoint> calculateMatrix() {
        return calculateMatrix(1, 24);
    }

    public List<QuadrantPoint> calculateMatrix(int rocPeriod, int momentumPeriod) {
        TreeMap<LocalDate, Double> growthRaw = gateway.getSeriesData(GROWTH_SERIES);
        TreeMap<LocalDate, Double> inflationRaw = gateway.getSeriesData(INFLATION_SERIES);

        if (growthRaw == null || inflationRaw == null) return Collections.emptyList();

        TreeMap<LocalDate, Double> growthROC = calculateROC(growthRaw, rocPeriod);
        TreeMap<LocalDate, Double> inflationROC = calculateROC(inflationRaw, rocPeriod);

        Set<LocalDate> allDates = new TreeSet<>(growthROC.keySet());
        allDates.retainAll(inflationROC.keySet());

        List<QuadrantPoint> history = new ArrayList<>();
        List<LocalDate> datesList = new ArrayList<>(allDates);
        
        for (int i = momentumPeriod; i < datesList.size(); i++) {
            LocalDate date = datesList.get(i);
            LocalDate prevDate = datesList.get(i - momentumPeriod);

            double g = growthROC.get(date);
            double iVal = inflationROC.get(date);
            
            double deltaG = g - growthROC.get(prevDate);
            double deltaI = iVal - inflationROC.get(prevDate);

            history.add(createPoint(date, deltaG, deltaI));
        }

        Collections.reverse(history);
        return history;
    }

    private QuadrantPoint createPoint(LocalDate date, double deltaG, double deltaI) {
        String quadrant, action;
        if (deltaG >= 0) {
            if (deltaI >= 0) {
                quadrant = "Inflationary Boom";
                action = "→ Commodities, Gold, Cyclicals, Value/EM stocks";
            } else {
                quadrant = "Deflationary Boom";
                action = "→ Growth stocks (Tech/Quality), Long bonds, REITs";
            }
        } else {
            if (deltaI >= 0) {
                quadrant = "Inflationary Bust (Stagflation)";
                action = "→ Cash / Short T-bills only";
            } else {
                quadrant = "Deflationary Bust";
                action = "→ Long Treasuries (TLTSIM/EDV) + Cash";
            }
        }
        
        double scale = 2.0; 
        double x = 50 + (deltaG / scale) * 50;
        double y = 50 - (deltaI / scale) * 50;

        x = Math.max(5, Math.min(95, x));
        y = Math.max(5, Math.min(95, y));

        String eventName = FAMOUS_EVENTS.get(date.withDayOfMonth(1));
        return new QuadrantPoint(date.toString(), deltaG, deltaI, x, y, quadrant, action, eventName);
    }

    private TreeMap<LocalDate, Double> calculateROC(TreeMap<LocalDate, Double> raw, int period) {
        TreeMap<LocalDate, Double> roc = new TreeMap<>();
        for (Map.Entry<LocalDate, Double> entry : raw.entrySet()) {
            LocalDate date = entry.getKey();
            LocalDate past = date.minusMonths(period);
            if (raw.containsKey(past)) {
                double current = entry.getValue();
                double pastVal = raw.get(past);
                if (pastVal != 0) {
                    roc.put(date, ((current / pastVal) - 1) * 100);
                }
            }
        }
        return roc;
    }
}
