package com.optimism.screener.domain.cache;

import com.optimism.screener.domain.entity.StockMetrics;
import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "daily_cache", uniqueConstraints = @UniqueConstraint(columnNames = {"cache_date", "symbol"}))
public class DailyCache extends PanacheEntity {

    @Column(name = "cache_date", nullable = false)
    public LocalDate cacheDate;

    @Column(nullable = false)
    public String symbol;

    @Column
    public String stockName;

    @Column
    public String sector;

    @Column
    public String subSector;

    @Column
    public String price;

    @Column
    public String peTtm;

    @Column
    public String gfValue;

    @Column
    public String valuation;

    @Column
    public String gfScore;

    @Column
    public String evaYield;

    @Column
    public Integer moatScore;

    @Column
    public Integer financialStrengthRank;

    @Column
    public Integer profitabilityRank;

    @Column
    public Integer growthRank;

    @Column
    public Integer gfValueRank;

    @Column
    public Integer momentumRank;

    @Column
    public Double qualityScore;

    @Column
    public Double momentumScore;

    @Column
    public Double valueScore;

    @Column
    public List<StockMetrics.FactorTag> tags = new ArrayList<>();   // ← the list you asked for

    @Column
    public String status;

    // ────────────────────────────────────────────────
    // Existing find method
    // ────────────────────────────────────────────────
    public static List<DailyCache> findByDate(LocalDate date) {
        return list("cacheDate", date);
    }

    // ────────────────────────────────────────────────
    // NEW: Delete all entries for a given date
    // ────────────────────────────────────────────────
    public static long deleteByDate(LocalDate date) {
        return delete("cacheDate", date);
    }

    public static void saveCache(
            LocalDate date,
            String symbol,
            String stockName,
            String sector,
            String subSector,
            String price,
            String peTtm,
            String gfValue,
            String valuation,
            String gfScore,
            String evaYield,
            Integer moatScore,
            Integer financialStrengthRank,
            Integer profitabilityRank,
            Integer growthRank,
            Integer gfValueRank,
            Integer momentumRank,
            Double qualityScore,
            Double momentumScore,
            Double valueScore,
            List<StockMetrics.FactorTag> tags,
            String status
    ) {
        DailyCache cache = find("cacheDate = ?1 and symbol = ?2", date, symbol).firstResult();
        if (cache == null) {
            cache = new DailyCache();
            cache.cacheDate = date;
            cache.symbol = symbol;
        }

        // Basic info
        cache.stockName = stockName;
        cache.sector = sector;
        cache.subSector = subSector;

        // Valuation & price metrics
        cache.price = price;
        cache.peTtm = peTtm;
        cache.gfValue = gfValue;
        cache.valuation = valuation;
        cache.gfScore = gfScore;
        cache.evaYield = evaYield;

        // Ranks (GuruFocus style: Financial Strength, Profitability, Growth, GF Value, Momentum)
        cache.moatScore = moatScore;
        cache.financialStrengthRank = financialStrengthRank;
        cache.profitabilityRank = profitabilityRank;
        cache.growthRank = growthRank;
        cache.gfValueRank = gfValueRank;
        cache.momentumRank = momentumRank;

        // Composite / custom scores
        cache.qualityScore = qualityScore;
        cache.momentumScore = momentumScore;
        cache.valueScore = valueScore;

        // Tags (e.g. GuruFocus-style factor flags like "High Growth", "Strong Moat", etc.)
        cache.tags = (tags != null) ? new ArrayList<>(tags) : new ArrayList<>();

        // Status (e.g. "Undervalued", "Overvalued", "Watch", etc.)
        cache.status = status;

        cache.persist();
    }
}
