package com.optimism.strategies.domain.strategy;

import java.time.LocalDate;
import java.util.*;

public class HarryBrowneInvestmentStrategy implements InvestmentStrategy {

    private static final Map<String, Double> ALLOCATION = Map.of(
        "QQQSIM", 0.25,   // Equities
        "TLTSIM", 0.25,    // Long Term Bonds
        "SHYSIM", 0.25,    // Cash
        "GLDSIM", 0.25     // Gold
    );
    public static final String BENCHMARK = "VTISIM";

    @Override
    public String getName() {
        return "Harry Browne Permanent Portfolio";
    }

    @Override
    public String getAction() {
        return "Permanent Allocation";
    }

    @Override
    public String getExplanation() {
        return "Designed by Harry Browne in the 1980s, the Permanent Portfolio is engineered to perform in all economic environments: Prosperity (Stocks), Inflation (Gold), Deflation (Long Bonds), and Recession (Cash).";
    }

    @Override
    public Set<String> getRequiredAssetTickers() {
        Set<String> tickers = new HashSet<>(ALLOCATION.keySet());
        tickers.add(BENCHMARK);
        return tickers;
    }

    @Override
    public Set<String> getTradableAssets() {
        return ALLOCATION.keySet();
    }

    @Override
    public String getBenchmarkTicker() {
        return BENCHMARK;
    }

    @Override
    public Map<String, Double> getDailyAllocations(LocalDate date, Map<String, Float> currentPrices, Map<String, TreeMap<LocalDate, Float>> historicalPrices) {
        return ALLOCATION;
    }

    @Override
    public String getTickerDisplayName(String ticker) {
        return switch (ticker) {
            case "QQQSIM" -> "EQUITIES (QQQSIM)";
            case "TLTSIM" -> "BONDS (TLTSIM)";
            case "SHYSIM" -> "CASH (SHYSIM)";
            case "GLDSIM" -> "GOLD (GLDSIM)";
            case BENCHMARK -> "S&P 500 (VTISIM)";
            default -> ticker;
        };
    }

    @Override
    public String getTickerColor(String ticker) {
        return switch (ticker) {
            case "QQQSIM" -> "blue";
            case "TLTSIM" -> "green";
            case "SHYSIM" -> "gray";
            case "GLDSIM" -> "gold";
            default -> "black";
        };
    }
}
