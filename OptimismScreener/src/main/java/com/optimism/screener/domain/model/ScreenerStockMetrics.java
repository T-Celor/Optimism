package com.optimism.screener.domain.model;

import java.util.ArrayList;
import java.util.List;

public class ScreenerStockMetrics {
    public String symbol;
    public String stockName;
    public String sector;
    public String subSector;
    public Double price;
    public Double gfValue;
    public Double valuation;
    public Double peTtm;
    public Double evaYield;
    public String gfScore;
    public Integer financialStrengthRank;
    public Integer profitabilityRank;
    public Integer growthRank;
    public Integer gfValueRank;
    public Integer momentumRank;
    public Double qualityScore;
    public Double momentumScore;
    public Double valueScore;
    public Integer moatScore;
    public String status;
    public List<String> tags = new ArrayList<>();
}
