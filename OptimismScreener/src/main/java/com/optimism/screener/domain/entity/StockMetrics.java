package com.optimism.screener.domain.entity;

import java.util.ArrayList;
import java.util.List;

public class StockMetrics {
    public String symbol;
    public String stockName = "";
    public String sector = "";
    public String subSector = "";
    public Double price;
    public Double peTtm;
    public Double gfValue;
    public String gfScore = "";
    public Double evaYield;
    public String status = "OK";
    public Double valuation;
    public Integer moatScore;
    // === NEW FIELDS (the 5 raw ranks + computed Quality / Momentum / Value) ===
    public Integer financialStrengthRank;   // e.g. 7
    public Integer profitabilityRank;       // e.g. 9
    public Integer growthRank;              // e.g. 9
    public Integer gfValueRank;             // e.g. 8
    public Integer momentumRank;            // e.g. 7

    public Double qualityScore;     // 0-10 (average of FS + Profitability + Growth)
    public Double momentumScore;    // = momentumRank
    public Double valueScore;       // = gfValueRank

    public List<FactorTag> tags = new ArrayList<>();   // ← the list you asked for

    // ==================== ENUM FOR TAGS ====================
    public enum FactorTag {
        HIGH_QUALITY, MEDIUM_QUALITY, LOW_QUALITY,
        STRONG_MOMENTUM, MEDIUM_MOMENTUM, WEAK_MOMENTUM,
        ATTRACTIVE_VALUE, FAIR_VALUE, POOR_VALUE
    }

    // ==================== HELPER TO PARSE " : 7/10" → 7 ====================
    public static int parseRank(String rawText) {
        if (rawText == null || rawText.isEmpty()) return 0;

        // Clean " : 7/10", "7/10", "Financial Strength: 7/10" etc.
        String cleaned = rawText.replace(" ", "").replace(":", "").replace("FinancialStrength", "")
                .replace("ProfitabilityRank", "").replace("GrowthRank", "")
                .replace("GFValueRank", "").replace("MomentumRank", "");

        int slashIndex = cleaned.indexOf("/10");
        if (slashIndex > 0) {
            String num = cleaned.substring(0, slashIndex);
            try {
                return Integer.parseInt(num);
            } catch (NumberFormatException ignored) {}
        }
        return 0;
    }
}