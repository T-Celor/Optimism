package com.optimism.valuation.domain.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class ValuationData {

    public String symbol;
    public String stockName;

    public ValuationInputs inputs;
    public ValuationDerivedMetrics derivedMetrics;
    public ValuationScores scores;

    public String status;

    public BigDecimal freeCashFlow;

    public BigDecimal calculatedPrice;
    public List<String> tags = new ArrayList<>(); // Added tags field

    public ValuationData() {
        this.inputs = new ValuationInputs();
        this.derivedMetrics = new ValuationDerivedMetrics();
        this.scores = new ValuationScores();
    }

    // =========================
    // INPUTS
    // =========================
    public static class ValuationInputs {
        public String sector;
        public String subSector;
        public BigDecimal price;
        public BigDecimal marketCap;
        public BigDecimal totalDebt;
        public BigDecimal cash;
        public BigDecimal ebitda;
        public BigDecimal netIncome;
        public BigDecimal totalRevenue;
        public BigDecimal bookValue;
        public BigDecimal sharesOutstanding;
        public BigDecimal beta;
        public BigDecimal taxRate;
        public BigDecimal interestExpense;
        public BigDecimal peTtm;
    }

    // =========================
    // DERIVED METRICS (mutability kept for internal pipeline)
    // =========================
    public static class ValuationDerivedMetrics {
        public BigDecimal capitalInvested;
        public BigDecimal nopat;
        public BigDecimal roic;
        public BigDecimal wacc;
        public BigDecimal evaYield;
    }

    // =========================
    // SCORES
    // =========================
    public static class ValuationScores {
        public BigDecimal qualityScore;
        public BigDecimal valueScore;
        public BigDecimal momentumScore;
        public BigDecimal profitabilityScore;
        public BigDecimal financialStrengthScore;
        public BigDecimal growthScore;
        public BigDecimal moatScore;
        public BigDecimal finalScore;
    }

    @Override
    public String toString() {
        return "ValuationData{" +
                "symbol='" + symbol + '\'' +
                ", stockName='" + stockName + '\'' +
                ", status='" + status + '\'' +
                ", freeCashFlow=" + freeCashFlow +
                ", calculatedPrice=" + calculatedPrice +
                '}';
    }
}
