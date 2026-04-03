package com.optimism.threeyield.service;

import com.optimism.threeyield.entity.YieldPoint;
import com.optimism.threeyield.entity.YieldResponse;
import io.quarkus.runtime.Startup;
import jakarta.enterprise.context.ApplicationScoped;
import org.jboss.logging.Logger;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@ApplicationScoped
@Startup
public class YieldService {

    private static final Logger LOG = Logger.getLogger(YieldService.class);

    private static final String[] SERIES_IDS = {
            "T10YIE",   // Breakeven Inflation
            "DFII20",   // Real 20Y Yield
            "T10Y2Y"    // 10Y - 2Y Spread
    };

    private static final String[] SERIES_NAMES = {
            "Breakeven Inflation (T10YIE)",
            "20Y Real Yield (DFII20)",
            "10Y-2Y Spread (T10Y2Y)"
    };

    private static final String[] COLORS = {"#ef4444", "#10b981", "#3b82f6"};

    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)           // ← More reliable with FRED
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    private final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public YieldResponse getYieldStrategy() {
        try {
            Map<String, TreeMap<LocalDate, Double>> seriesData = new HashMap<>();

            for (String id : SERIES_IDS) {
                String url = "https://fred.stlouisfed.org/graph/fredgraph.csv?id=" + id;
                HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                        .timeout(Duration.ofSeconds(15))
                        .header("User-Agent", "GavekalMatrix/1.0 (contact@example.com)")
                        .header("Accept", "text/csv")
                        .build();

                HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());

                if (response.statusCode() != 200) {
                    LOG.warn("FRED error " + response.statusCode() + " for " + id);
                    continue;
                }

                TreeMap<LocalDate, Double> data = parseFREDCSV(response.body());
                seriesData.put(id, data);
            }

            // Build history (common dates + compute red line)
            Set<LocalDate> allDates = new TreeSet<>();
            seriesData.values().forEach(map -> allDates.addAll(map.keySet()));

            List<YieldPoint> history = new ArrayList<>();

            for (LocalDate date : allDates) {
                Double t10yie = seriesData.getOrDefault("T10YIE", new TreeMap<>()).get(date);
                Double dfii20 = seriesData.getOrDefault("DFII20", new TreeMap<>()).get(date);
                Double t10y2y = seriesData.getOrDefault("T10Y2Y", new TreeMap<>()).get(date);

                if (t10yie != null && dfii20 != null && t10y2y != null) {
                    // Red line = T10YIE - T10Y2Y
                    Double t10yieMinust10y2y =t10yie - t10y2y;

                    Map<String, Double> values = new HashMap<>();
                    values.put("T10YIE-T10Y2Y", t10yieMinust10y2y);
                    values.put("DFII20", dfii20);
                    values.put("T10Y2Y", t10y2y);

                    history.add(new YieldPoint(date.toString(), values));
                }
            }

            if (history.isEmpty()) {
                return new YieldResponse(null, "No data", "No valid series data found", "gray", null);
            }

            // Latest point
            YieldPoint latest = history.get(history.size() - 1);
            Map<String, Double> latestValues = latest.values();

            // Determine highest among the three effective lines
            double red   = latestValues.getOrDefault("T10YIE-T10Y2Y", Double.NEGATIVE_INFINITY);
            double green = latestValues.getOrDefault("DFII20",   Double.NEGATIVE_INFINITY);
            double blue  = latestValues.getOrDefault("T10Y2Y",   Double.NEGATIVE_INFINITY);

            double maxValue = Math.max(red, Math.max(green, blue));
            String winner;
            String color, action, explanation;

            if (maxValue == red) {
                winner = "T10YIE-T10Y2Y";
                color = "red";
                action = "Buy Gold / Inflation Hedge";
                explanation = "Highest adjusted breakeven (T10YIE - T10Y2Y) → inflation premium dominates";
            } else if (maxValue == green) {
                winner = "DFII20";
                color = "green";
                action = "Buy Long Term Bonds / Risk-off Market";
                explanation = "Highest real long-term yield → attractive real returns";
            } else if (maxValue == blue) {
                winner = "T10Y2Y";
                color = "blue";
                action = "Buy Equities / Risk-on Market";
                explanation = "Highest yield curve spread → risk-on environment";
            } else {
                color = "gray";
                action = "No clear signal";
                explanation = "Insufficient or tied data";
            }

            return new YieldResponse(
                    latest.date(),
                    action,
                    explanation,
                    color,
                    history
            );

        } catch (Exception e) {
            LOG.error("Yield strategy failed", e);
            return new YieldResponse(null, "Error", e.getMessage(), "gray", null);
        }
    }

    private TreeMap<LocalDate, Double> parseFREDCSV(String csv) {
        TreeMap<LocalDate, Double> map = new TreeMap<>();
        String[] lines = csv.split("\n");

        for (int i = 1; i < lines.length; i++) {
            String[] parts = lines[i].split(",");
            if (parts.length < 2) continue;

            try {
                LocalDate date = LocalDate.parse(parts[0].trim(), dateFormatter);
                String val = parts[1].trim();
                if (!val.isEmpty() && !val.equals(".") && !val.equals("-")) {
                    map.put(date, Double.parseDouble(val));
                }
            } catch (Exception ignored) {}
        }
        return map;
    }
}