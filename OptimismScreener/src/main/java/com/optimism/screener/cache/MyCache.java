package com.optimism.screener.cache;

import com.optimism.screener.entity.StockMetrics;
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

    // Keep track of stock keys for retrieveAll
    private final List<String> stockKeys = new CopyOnWriteArrayList<>();

    public Object get(String key) {
        try {
            Object value = cache.as(CaffeineCache.class).get(key, k -> null).await().indefinitely();
            if (value == null) {
                System.out.println("[MyCache] GET \"" + key + "\" → miss");
                return null;
            }
            System.out.println("[MyCache] GET \"" + key + "\" → found");
            return value;
        } catch (Exception e) {
            System.out.println("[MyCache] GET \"" + key + "\" → error: " + e.getMessage());
            return null;
        }
    }

    public void put(String key, Object value) {
        if (value == null) {
            remove(key);
            return;
        }
        cache.as(CaffeineCache.class).put(key, CompletableFuture.completedFuture(value));
        System.out.println("[MyCache] PUT \"" + key + "\"");
    }

    public StockMetrics getStockMetrics(String symbol) {
        String key = "StockMetrics/" + symbol;
        try {
            Object value = cache.as(CaffeineCache.class).get(key, k -> null).await().indefinitely();
            if (value instanceof StockMetrics) {
                return (StockMetrics) value;
            }
        } catch (Exception e) {
            System.out.println("[MyCache] Error retrieving StockMetrics for " + symbol + ": " + e.getMessage());
        }
        return null;
    }

    public void putStockMetrics(String symbol, StockMetrics metrics) {
        String key = "StockMetrics/" + symbol;
        cache.as(CaffeineCache.class).put(key, CompletableFuture.completedFuture(metrics));
        if (!stockKeys.contains(key)) {
            stockKeys.add(key);
        }
        System.out.println("[MyCache] PUT StockMetrics for \"" + symbol + "\"");
    }

    public List<StockMetrics> retrieveAll() {
        List<StockMetrics> stocks = new ArrayList<>();
        for (String key : stockKeys) {
            try {
                Object value = cache.as(CaffeineCache.class).get(key, k -> null).await().indefinitely();
                if (value instanceof StockMetrics) {
                    stocks.add((StockMetrics) value);
                }
            } catch (Exception e) {
                System.out.println("[MyCache] Error retrieving " + key + ": " + e.getMessage());
            }
        }
        return stocks;
    }

    public void remove(String key) {
        cache.invalidate(key).await().indefinitely();
        stockKeys.remove(key);
        System.out.println("[MyCache] REMOVE \"" + key + "\"");
    }

    public void clear() {
        cache.invalidateAll().await().indefinitely();
        stockKeys.clear();
        System.out.println("[MyCache] 🔥 CLEARED ALL CACHE!");
    }

    @Transactional
    public void loadFromDatabase(LocalDate date) {
        System.out.println("[MyCache] 📂 Loading cache from database for date: " + date);
        List<DailyCache> dbCache = DailyCache.findByDate(date);

        if (dbCache.isEmpty()) {
            System.out.println("[MyCache] ⚠️ No data found in database for " + date);
            return;
        }

        for (DailyCache dc : dbCache) {
            StockMetrics metrics = new StockMetrics();
            metrics.symbol              = dc.symbol;
            metrics.stockName           = dc.stockName;
            metrics.sector              = dc.sector;
            metrics.subSector           = dc.subSector;

            metrics.price               = parseDouble(dc.price);
            metrics.peTtm               = parseDouble(dc.peTtm);
            metrics.gfValue             = parseDouble(dc.gfValue);
            metrics.valuation           = parseDouble(dc.valuation);
            metrics.gfScore             = dc.gfScore;               // already String
            metrics.evaYield            = parseDouble(dc.evaYield);

            // ── NEW FIELDS (fully populated now) ─────────────────────────────
            metrics.moatScore              = dc.moatScore;
            metrics.financialStrengthRank  = dc.financialStrengthRank;
            metrics.profitabilityRank      = dc.profitabilityRank;
            metrics.growthRank             = dc.growthRank;
            metrics.gfValueRank            = dc.gfValueRank;
            metrics.momentumRank           = dc.momentumRank;

            metrics.qualityScore           = dc.qualityScore;
            metrics.momentumScore          = dc.momentumScore;
            metrics.valueScore             = dc.valueScore;

            metrics.tags                   = (dc.tags != null)
                    ? new ArrayList<>(dc.tags)
                    : new ArrayList<>();

            metrics.status                 = dc.status;
            putStockMetrics(dc.symbol, metrics);
        }

        System.out.println("[MyCache] ✅ Loaded " + dbCache.size() + " stocks from database");
    }

    @Transactional
    public void saveToDatabase(LocalDate date) {
        System.out.println("💾 Auto-saving cache to database...");
        System.out.println("[MyCache] 💾 Saving cache to database for date: " + date);
        List<StockMetrics> stocks = retrieveAll();

        int saved = 0;
        for (StockMetrics stock : stocks) {
            DailyCache.saveCache(
                    date,
                    stock.symbol,
                    stock.stockName,
                    stock.sector,
                    stock.subSector,

                    toString(stock.price),
                    toString(stock.peTtm),
                    toString(stock.gfValue),
                    toString(stock.valuation),
                    stock.gfScore,
                    toString(stock.evaYield),

                    stock.moatScore,
                    stock.financialStrengthRank,
                    stock.profitabilityRank,
                    stock.growthRank,
                    stock.gfValueRank,
                    stock.momentumRank,

                    stock.qualityScore,
                    stock.momentumScore,
                    stock.valueScore,

                    stock.tags,
                    stock.status
            );
            saved++;
        }

        System.out.println("[MyCache] ✅ Saved " + saved + " stocks to database for " + date);
    }

    private String toString(Double value) {
        return value != null ? String.valueOf(value) : null;
    }

    @Transactional
    public StockMetrics getOrLoadFromDb(String symbol, LocalDate date) {
        // First check cache
        StockMetrics cached = getStockMetrics(symbol);
        if (cached != null) {
            return cached;
        }

        // Then check database for today's date
        DailyCache dbCache = DailyCache.find("cacheDate = ?1 and symbol = ?2", date, symbol).firstResult();
        if (dbCache != null) {
            System.out.println("[MyCache] 📂 Found " + symbol + " in database for " + date);
            StockMetrics metrics = new StockMetrics();
            metrics.symbol = dbCache.symbol;
            metrics.stockName = dbCache.stockName;
            metrics.sector = dbCache.sector;
            metrics.subSector = dbCache.subSector;
            metrics.price = parseDouble(dbCache.price);
            metrics.peTtm = parseDouble(dbCache.peTtm);
            metrics.gfValue = parseDouble(dbCache.gfValue);
            metrics.valuation = parseDouble(dbCache.valuation);
            metrics.gfScore = dbCache.gfScore;
            metrics.evaYield = parseDouble(dbCache.evaYield);
            metrics.status = dbCache.status;

            // Store in cache for future requests
            putStockMetrics(symbol, metrics);
            return metrics;
        }

        return null; // Not in cache or database
    }

    private Double parseDouble(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}