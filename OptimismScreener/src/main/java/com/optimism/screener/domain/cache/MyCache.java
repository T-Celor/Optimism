package com.optimism.screener.domain.cache;
import com.optimism.screener.domain.entity.StockMetrics;
import io.quarkus.cache.Cache;
import io.quarkus.cache.CacheName;
import io.quarkus.cache.CaffeineCache;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;

@ApplicationScoped
public class MyCache {

    @Inject
    @CacheName("mycache")
    Cache cache;

    private final List<String> stockKeys = new CopyOnWriteArrayList<>();

    public Object get(String key) {
        try {
            return cache.as(CaffeineCache.class).get(key, k -> null).await().indefinitely();
        } catch (Exception e) {
            return null;
        }
    }

    public void put(String key, Object value) {
        if (value == null) {
            remove(key);
            return;
        }
        cache.as(CaffeineCache.class).put(key, CompletableFuture.completedFuture(value));
    }

    public StockMetrics getStockMetrics(String symbol) {
        String key = "StockMetrics/" + symbol;
        try {
            Object value = cache.as(CaffeineCache.class).get(key, k -> null).await().indefinitely();
            if (value instanceof StockMetrics) return (StockMetrics) value;
        } catch (Exception e) {}
        return null;
    }

    public void putStockMetrics(String symbol, StockMetrics metrics) {
        putStockMetrics(symbol, metrics, true);
    }

    @Transactional
    public void putStockMetrics(String symbol, StockMetrics metrics, boolean persist) {
        String key = "StockMetrics/" + symbol;
        cache.as(CaffeineCache.class).put(key, CompletableFuture.completedFuture(metrics));
        if (!stockKeys.contains(key)) stockKeys.add(key);

        if (persist) saveSingleStockToDatabase(metrics, LocalDate.now());
        System.out.println("[MyCache] PUT \"" + symbol + "\" (Persist: " + persist + ")");
    }

    @Transactional
    public void saveSingleStockToDatabase(StockMetrics stock, LocalDate date) {
        DailyCache.saveCache(
                date, stock.symbol, stock.stockName, stock.sector, stock.subSector,
                toString(stock.price), toString(stock.peTtm), toString(stock.gfValue),
                toString(stock.valuation), stock.gfScore, toString(stock.evaYield),
                stock.moatScore, stock.financialStrengthRank, stock.profitabilityRank,
                stock.growthRank, stock.gfValueRank, stock.momentumRank,
                stock.qualityScore, stock.momentumScore, stock.valueScore,
                stock.tags, stock.status
        );
    }

    public List<StockMetrics> retrieveAll() {
        List<StockMetrics> stocks = new ArrayList<>();
        for (String key : stockKeys) {
            Object value = get(key);
            if (value instanceof StockMetrics) stocks.add((StockMetrics) value);
        }
        return stocks;
    }

    public void remove(String key) {
        cache.invalidate(key).await().indefinitely();
        stockKeys.remove(key);
    }

    public void clear() {
        cache.invalidateAll().await().indefinitely();
        stockKeys.clear();
        System.out.println("[MyCache] Cache Cleared");
    }

    @Transactional
    public void loadFromDatabase(LocalDate date) {
        System.out.println("[MyCache] [LOAD] Checking database for: " + date);
        List<com.optimism.screener.domain.cache.DailyCache> dbCache = com.optimism.screener.domain.cache.DailyCache.findByDate(date);
        if (dbCache.isEmpty()) return;

        for (com.optimism.screener.domain.cache.DailyCache dc : dbCache) {
            putStockMetrics(dc.symbol, mapFromDailyCache(dc), false);
        }
        System.out.println("[MyCache] [OK] Loaded " + dbCache.size() + " stocks from database");
    }

    @Transactional
    public void saveToDatabase(LocalDate date) {
        List<StockMetrics> stocks = retrieveAll();
        for (StockMetrics stock : stocks) saveSingleStockToDatabase(stock, date);
        System.out.println("[MyCache] [OK] Saved " + stocks.size() + " stocks to database");
    }

    @Transactional
    public StockMetrics getOrLoadFromDb(String symbol, LocalDate date) {
        StockMetrics cached = getStockMetrics(symbol);
        if (cached != null) return cached;

        com.optimism.screener.domain.cache.DailyCache dbEntry = com.optimism.screener.domain.cache.DailyCache.find("cacheDate = ?1 and symbol = ?2", date, symbol).firstResult();
        if (dbEntry != null) {
            StockMetrics metrics = mapFromDailyCache(dbEntry);
            putStockMetrics(symbol, metrics, false);
            return metrics;
        }
        return null;
    }

    @Transactional
    public void removeAndUnloadFromDb(String symbol) {
        // Supprimer du cache
        remove("StockMetrics/" + symbol);

        // Supprimer de la base de données
        com.optimism.screener.domain.cache.DailyCache.delete("symbol = ?1", symbol);
    }




    private StockMetrics mapFromDailyCache(com.optimism.screener.domain.cache.DailyCache dc) {
        StockMetrics m = new StockMetrics();
        m.symbol = dc.symbol; m.stockName = dc.stockName; m.sector = dc.sector; m.subSector = dc.subSector;
        m.price = parseDouble(dc.price); m.peTtm = parseDouble(dc.peTtm); m.gfValue = parseDouble(dc.gfValue);
        m.valuation = parseDouble(dc.valuation); m.gfScore = dc.gfScore; m.evaYield = parseDouble(dc.evaYield);
        m.moatScore = dc.moatScore; m.financialStrengthRank = dc.financialStrengthRank;
        m.profitabilityRank = dc.profitabilityRank; m.growthRank = dc.growthRank;
        m.gfValueRank = dc.gfValueRank; m.momentumRank = dc.momentumRank;
        m.qualityScore = dc.qualityScore; m.momentumScore = dc.momentumScore; m.valueScore = dc.valueScore;
        m.tags = (dc.tags != null) ? new ArrayList<>(dc.tags) : new ArrayList<>(); m.status = dc.status;
        return m;
    }

    private String toString(Double v) { return v != null ? String.valueOf(v) : null; }
    private Double parseDouble(String v) {
        try { return (v == null || v.isBlank()) ? null : Double.parseDouble(v); } catch (Exception e) { return null; }
    }
}
