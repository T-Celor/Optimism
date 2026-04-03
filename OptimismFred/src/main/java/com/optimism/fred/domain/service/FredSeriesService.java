package com.optimism.fred.domain.service;

import com.optimism.fred.domain.port.SeriesFetcher;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jboss.logging.Logger;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

@ApplicationScoped
public class FredSeriesService {

    private static final Logger LOG = Logger.getLogger(FredSeriesService.class);
    
    @Inject
    SeriesFetcher fetcher;

    private final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    
    // In-memory cache for FRED data (SeriesId -> Data)
    private static final Map<String, TreeMap<LocalDate, Double>> CACHE = new ConcurrentHashMap<>();
    private static final Map<String, Long> CACHE_TIMESTAMPS = new ConcurrentHashMap<>();
    private static final long CACHE_TTL_MS = 12 * 3600_000; // 12-hour TTL for macro data

    public TreeMap<LocalDate, Double> getSeriesData(String seriesId) {
        long now = System.currentTimeMillis();
        if (CACHE.containsKey(seriesId) && (now - CACHE_TIMESTAMPS.get(seriesId) < CACHE_TTL_MS)) {
            LOG.debugf("FredSeriesService - Cache hit for %s", seriesId);
            return CACHE.get(seriesId);
        }

        LOG.infof("FredSeriesService - Cache miss for %s. Fetching from source...", seriesId);
        String csv = fetcher.fetchSeriesCsv(seriesId);
        TreeMap<LocalDate, Double> data = parseCsvToMap(csv);
        
        if (data != null && !data.isEmpty()) {
            CACHE.put(seriesId, data);
            CACHE_TIMESTAMPS.put(seriesId, now);
        }
        
        return data;
    }

    private TreeMap<LocalDate, Double> parseCsvToMap(String csvBody) {
        TreeMap<LocalDate, Double> map = new TreeMap<>();
        if (csvBody == null || csvBody.isEmpty()) return map;

        String[] lines = csvBody.split("\n");

        for (int i = 1; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty()) continue;

            String[] parts = line.split(",");
            if (parts.length < 2) continue;

            try {
                LocalDate date = LocalDate.parse(parts[0].trim(), dateFormatter);
                String valStr = parts[1].trim();
                if (valStr.isEmpty() || valStr.equals(".")) continue;

                double value = Double.parseDouble(valStr);
                map.put(date, value);
            } catch (Exception ignored) {}
        }
        return map;
    }
}
