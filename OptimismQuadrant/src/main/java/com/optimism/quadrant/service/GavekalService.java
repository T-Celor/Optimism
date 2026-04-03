package com.optimism.quadrant.service;

import com.optimism.quadrant.entity.DataPoint;
import com.optimism.quadrant.entity.MatrixResponse;
import io.quarkus.runtime.Startup;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import java.io.IOException;
import java.io.PrintWriter;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.TimeUnit;

@ApplicationScoped
@Startup
public class GavekalService {

    private static final Logger LOG = Logger.getLogger(GavekalService.class);

    // Current choice: employment for growth, core PCE for inflation
    private static final String GROWTH_SERIES   = "PAYEMS";    // All Employees, Total Nonfarm
    private static final String INFLATION_SERIES = "PCEPILFE"; // Core PCE Price Index

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)           // ← More reliable with FRED
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    @ConfigProperty(name = "gavekal.csv.path", defaultValue = "gavekal_history.csv")
    String csvPath;

    private List<DataPoint> cachedHistory = new ArrayList<>();
    private DataPoint cachedCurrent = null;

    public MatrixResponse getCurrentMatrix() {
        LOG.info("Fetching latest FRED data and calculating simplified Gavekal Matrix...");

        try {
            Map<String, TreeMap<LocalDate, Double>> rawData = new HashMap<>();
            rawData.put(GROWTH_SERIES,   fetchSeriesWithRetry(GROWTH_SERIES));
            rawData.put(INFLATION_SERIES, fetchSeriesWithRetry(INFLATION_SERIES));

            Map<String, TreeMap<LocalDate, Double>> yoyData = new HashMap<>();
            yoyData.put(GROWTH_SERIES,   calculateYoY(rawData.get(GROWTH_SERIES)));
            yoyData.put(INFLATION_SERIES, calculateYoY(rawData.get(INFLATION_SERIES)));

            List<DataPoint> history = buildHistory(yoyData);

            if (history.isEmpty()) {
                LOG.warn("No data after calculation - falling back to cache");
                if (!cachedHistory.isEmpty()) {
                    history = cachedHistory;
                } else {
                    throw new RuntimeException("No data available and no cache exists");
                }
            }

            DataPoint current = history.get(0);

            cachedHistory = new ArrayList<>(history);
            cachedCurrent = current;

            saveToCSV(history);

            LOG.infof("SUCCESS → CURRENT: %s | Growth: %.1f%% | Inflation: %.1f%%",
                    current.quadrant(), current.growthYoY(), current.inflationYoY());

            return new MatrixResponse(history, current, "Data successfully updated from FRED");

        } catch (Exception e) {
            LOG.error("Failed to fetch fresh data. Using last known cache.", e);
            if (!cachedHistory.isEmpty()) {
                return new MatrixResponse(cachedHistory, cachedCurrent,
                        "Using cached data (FRED temporarily unavailable)");
            }
            throw new RuntimeException("No data available. FRED is unreachable and no cache exists.", e);
        }
    }

    private TreeMap<LocalDate, Double> fetchSeriesWithRetry(String seriesId) throws Exception {
        int maxRetries = 3;
        long backoffMs = 1000;

        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            try {
                String url = "https://fred.stlouisfed.org/graph/fredgraph.csv?id=" + seriesId;
                HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                        .timeout(Duration.ofSeconds(15))
                        .header("User-Agent", "GavekalMatrix/1.0 (contact@example.com)")
                        .header("Accept", "text/csv")
                        .build();

                HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());

                if (response.statusCode() != 200) {
                    throw new IOException("Unexpected HTTP status: " + response.statusCode());
                }

                return parseCsvToMap(response.body());

            } catch (Exception e) {
                LOG.warnf("Attempt %d/%d failed for %s: %s - %s",
                        attempt, maxRetries, seriesId, e.getClass().getSimpleName(), e.getMessage());
                if (attempt == maxRetries) {
                    throw e;
                }
                TimeUnit.MILLISECONDS.sleep(backoffMs);
                backoffMs *= 2;
            }
        }
        throw new IOException("All retries failed for " + seriesId);
    }

    private TreeMap<LocalDate, Double> parseCsvToMap(String csvBody) {
        TreeMap<LocalDate, Double> map = new TreeMap<>();
        String[] lines = csvBody.split("\n");
        int skipped = 0;

        for (int i = 1; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty()) continue;

            String[] parts = line.split(",");
            if (parts.length < 2) {
                skipped++;
                continue;
            }

            try {
                LocalDate date = LocalDate.parse(parts[0].trim(), DATE_FORMAT);
                String valStr = parts[1].trim();
                if (valStr.isEmpty() || valStr.equals(".")) continue;

                double value = Double.parseDouble(valStr);
                map.put(date, value);  // ← allow zero & negative values
            } catch (Exception e) {
                skipped++;
            }
        }

        if (skipped > 5) {
            LOG.warnf("Skipped %d problematic lines while parsing CSV", skipped);
        }
        if (map.isEmpty()) {
            LOG.error("Parsed CSV map is empty – check FRED response format or network");
        }

        return map;
    }

    private TreeMap<LocalDate, Double> calculateYoY(TreeMap<LocalDate, Double> raw) {
        TreeMap<LocalDate, Double> yoy = new TreeMap<>();
        for (Map.Entry<LocalDate, Double> entry : raw.entrySet()) {
            LocalDate date = entry.getKey();
            LocalDate past = date.minusMonths(12);
            if (raw.containsKey(past)) {
                double current = entry.getValue();
                double pastVal = raw.get(past);
                if (pastVal != 0) {
                    yoy.put(date, (current / pastVal - 1) * 100);
                }
            }
        }
        return yoy;
    }

    private List<DataPoint> buildHistory(Map<String, TreeMap<LocalDate, Double>> yoyData) {
        Set<LocalDate> allDates = new TreeSet<>();
        for (TreeMap<LocalDate, Double> m : yoyData.values()) {
            allDates.addAll(m.keySet());
        }

        List<DataPoint> history = new ArrayList<>();

        for (LocalDate date : allDates) {
            double growthYoY = yoyData.get(GROWTH_SERIES).getOrDefault(date, 0.0);
            double inflationYoY = yoyData.get(INFLATION_SERIES).getOrDefault(date, 0.0);

            if (growthYoY == 0 || inflationYoY == 0) continue;

            boolean positiveGrowth   = growthYoY   > 0;
            boolean positiveInflation = inflationYoY > 0;

            String quadrant, action;
            if (positiveGrowth && positiveInflation) {
                quadrant = "Inflationary Boom";
                action   = "→ Commodities, Gold, Cyclicals, Value/EM stocks";
            } else if (positiveGrowth) {
                quadrant = "Deflationary Boom";
                action   = "→ Growth stocks (Tech/Quality), Long bonds, REITs";
            } else if (positiveInflation) {
                quadrant = "Inflationary Bust (Stagflation)";
                action   = "→ Cash / Short T-bills only";
            } else {
                quadrant = "Deflationary Bust";
                action   = "→ Long Treasuries (TLT/EDV) + Cash";
            }

            history.add(new DataPoint(date.toString(), growthYoY, inflationYoY, quadrant, action));
        }

        Collections.reverse(history);
        return history.subList(0, Math.min(24, history.size()));
    }

    private void saveToCSV(List<DataPoint> history) {
        try (PrintWriter pw = new PrintWriter(csvPath)) {
            pw.println("Date,GrowthYoY,InflationYoY,Quadrant,Action");
            for (DataPoint p : history) {
                pw.printf("%s,%.2f,%.2f,\"%s\",\"%s\"%n",
                        p.date(), p.growthYoY(), p.inflationYoY(), p.quadrant(), p.action());
            }
            LOG.info("History saved to " + csvPath);
        } catch (Exception e) {
            LOG.warn("Could not save CSV", e);
        }
    }
}