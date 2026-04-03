package com.optimism.strategies.domain.strategy;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class BarbellPortfolioInvestmentStrategy implements InvestmentStrategy {

    public static final String TICKER_KMLM = "KMLMSIM";
    public static final String TICKER_SHY = "SHYSIM";
    public static final String TICKER_XLK = "XLKSIM";
    public static final String TICKER_XLP = "XLPSIM";
    public static final String TICKER_XLV = "XLVSIM";
    public static final String TICKER_TLT = "TLTSIM";
    public static final String TICKER_GOLD = "GLDSIM";
    public static final String TICKER_SBR = "SBRSIM";
    public static final String BENCHMARK = "VTISIM";

    private final double leverageFactor;

    private static final double TARGET_WEIGHT = 1.0 / 8.0; // Equally weighted for 6 assets

    public BarbellPortfolioInvestmentStrategy() {
        this(2.0); // Default leverage factor
    }

    public BarbellPortfolioInvestmentStrategy(double leverageFactor) {
        this.leverageFactor = leverageFactor;
    }

    @Override
    public String getName() {
        return "Barbell Portfolio";
    }

    @Override
    public String getAction() {
        return "Maintain equal weighting across specified assets, with leverage on all except SHYSIM.";
    }

    @Override
    public String getExplanation() {
        return "A barbell strategy equally weighted across SHYSIM, XLKSIM, XLVSIM, XLPSIM, TLTSIM, and GLDSIM. Leverage is applied to all assets except SHYSIM to balance risk and return.";
    }

    @Override
    public Set<String> getRequiredAssetTickers() {
        return Set.of(TICKER_SHY, TICKER_XLK, TICKER_XLP, TICKER_XLV, TICKER_TLT, TICKER_GOLD, TICKER_SBR, TICKER_KMLM, BENCHMARK);
    }

    @Override
    public Set<String> getTradableAssets() {
        return Set.of(TICKER_SHY, TICKER_XLK, TICKER_XLP, TICKER_XLV, TICKER_TLT, TICKER_GOLD, TICKER_SBR, TICKER_KMLM);
    }

    @Override
    public String getBenchmarkTicker() {
        return BENCHMARK;
    }

    @Override
    public Map<String, Double> getDailyAllocations(LocalDate date, Map<String, Float> currentPrices, Map<String, java.util.TreeMap<LocalDate, Float>> historicalPrices) {
        return Map.of(
                TICKER_SBR, TARGET_WEIGHT,
                TICKER_KMLM, TARGET_WEIGHT,
                TICKER_SHY, TARGET_WEIGHT,
                TICKER_XLK, TARGET_WEIGHT,
                TICKER_XLP, TARGET_WEIGHT,
                TICKER_XLV, TARGET_WEIGHT,
                TICKER_TLT, TARGET_WEIGHT,
                TICKER_GOLD, TARGET_WEIGHT
        );
    }

    public double getLeverageForTicker(String ticker) {
        return switch (ticker) {
            case TICKER_XLK, TICKER_XLP, TICKER_XLV, TICKER_TLT, TICKER_GOLD -> leverageFactor;
            default -> 1.0;
        };
    }

    @Override
    public String getTickerDisplayName(String ticker) {
        return switch (ticker) {
            case TICKER_SBR -> "SBR (Oil)";
            case TICKER_KMLM -> "KMLM";
            case TICKER_SHY -> "Short-Term Treasuries (SHY)";
            case TICKER_XLK -> (int)leverageFactor + "x Technology (XLK)";
            case TICKER_XLP -> (int)leverageFactor + "x Consumer Staples (XLP)";
            case TICKER_XLV -> (int)leverageFactor + "x Health Care (XLV)";
            case TICKER_TLT -> (int)leverageFactor + "x Long Bonds (TLT)";
            case TICKER_GOLD -> (int)leverageFactor + "x Gold (GLD)";
            case BENCHMARK -> "S&P 500 (VTISIM)";
            default -> ticker;
        };
    }

    @Override
    public String getTickerColor(String ticker) {
        return switch (ticker) {
            case TICKER_SBR -> "purple";
            case TICKER_KMLM -> "green";
            case TICKER_SHY -> "gray";
            case TICKER_XLK -> "blue";
            case TICKER_XLP -> "blue";
            case TICKER_XLV -> "blue";
            case TICKER_TLT -> "red";
            case TICKER_GOLD -> "yellow";
            default -> "white";
        };
    }
}
