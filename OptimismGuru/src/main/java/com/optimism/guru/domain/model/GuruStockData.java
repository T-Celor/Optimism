package com.optimism.guru.domain.model;

public class GuruStockData {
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

    @Override
    public String toString() {
        return "GuruStockData{" +
                "symbol='" + symbol + '\'' +
                ", stockName='" + stockName + '\'' +
                ", sector='" + sector + '\'' +
                ", subSector='" + subSector + '\'' +
                ", price=" + price +
                ", gfValue=" + gfValue +
                ", valuation=" + valuation +
                ", peTtm=" + peTtm +
                ", evaYield=" + evaYield +
                ", gfScore='" + gfScore + '\'' +
                ", financialStrengthRank=" + financialStrengthRank +
                ", profitabilityRank=" + profitabilityRank +
                ", growthRank=" + growthRank +
                ", gfValueRank=" + gfValueRank +
                ", momentumRank=" + momentumRank +
                ", qualityScore=" + qualityScore +
                ", momentumScore=" + momentumScore +
                ", valueScore=" + valueScore +
                ", moatScore=" + moatScore +
                ", status='" + status + '\'' +
                '}';
    }
}
