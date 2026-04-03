package com.optimism.strategies.domain.strategy;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class ALMAT100InvestmentStrategy implements InvestmentStrategy {

    public static final String TICKER_KMLM = "KMLMSIM";
    public static final String TICKER_SHY = "SHYSIM";
    public static final String TICKER_TLT = "TLTSIM";
    public static final String TICKER_QQQ = "QQQSIM";
    public static final String TICKER_GOLD = "GLDSIM";
    public static final String TICKER_SBR = "SBRSIM";
    public static final String BENCHMARK = "VTISIM";

    private final double leverageFactor;

    private static final double TARGET_WEIGHT = 0.1666; // Equally weighted

    public ALMAT100InvestmentStrategy() {
        this(3.0); // Default leverage factor
    }

    public ALMAT100InvestmentStrategy(double leverageFactor) {
        this.leverageFactor = leverageFactor;
    }

    @Override
    public String getName() {
        return "Adaptive Leveraged Multi-Asset 100% Threshold Rebalancing Portfolio (ALMAT-100)";
    }

    @Override
    public String getAction() {
        return "Maintain equal weighting, rebalance on 100% relative divergence.";
    }

    @Override
    public String getExplanation() {
        return "An equally weighted, multi-asset portfolio combining defensive, growth, inflation-hedge, and true diversifier exposures with selective " + (int)leverageFactor + "x leverage on higher-conviction assets. Rebalances only when any single asset has outperformed the total portfolio by more than 100% on a relative basis.";
    }

    @Override
    public Set<String> getRequiredAssetTickers() {
        return Set.of(TICKER_KMLM, TICKER_SHY, TICKER_TLT, TICKER_QQQ, TICKER_GOLD, TICKER_SBR, BENCHMARK);
    }

    @Override
    public Set<String> getTradableAssets() {
        return Set.of(TICKER_KMLM, TICKER_SHY, TICKER_TLT, TICKER_QQQ, TICKER_GOLD, TICKER_SBR);
    }

    @Override
    public String getBenchmarkTicker() {
        return BENCHMARK;
    }

    @Override
    public Map<String, Double> getDailyAllocations(LocalDate date, Map<String, Float> currentPrices, Map<String, java.util.TreeMap<LocalDate, Float>> historicalPrices) {
        return Map.of(
                TICKER_KMLM, TARGET_WEIGHT,
                TICKER_SHY, TARGET_WEIGHT + 0.0004,
                TICKER_TLT, TARGET_WEIGHT,
                TICKER_QQQ, TARGET_WEIGHT,
                TICKER_GOLD, TARGET_WEIGHT,
                TICKER_SBR, TARGET_WEIGHT
        );
    }

    public double getLeverageForTicker(String ticker) {
        return switch (ticker) {
            case TICKER_TLT, TICKER_QQQ, TICKER_GOLD -> leverageFactor;
            default -> 1.0;
        };
    }

    @Override
    public String getTickerDisplayName(String ticker) {
        return switch (ticker) {
            case TICKER_KMLM -> "Managed Futures (KMLM)";
            case TICKER_SHY -> "Short-Term Treasuries (SHY)";
            case TICKER_TLT -> (int)leverageFactor + "x Long Bonds (TLT)";
            case TICKER_QQQ -> (int)leverageFactor + "x Nasdaq-100 (QQQ)";
            case TICKER_GOLD -> (int)leverageFactor + "x Gold";
            case TICKER_SBR -> "Energy Royalties (SBR)";
            case BENCHMARK -> "S&P 500 (VTISIM)";
            default -> ticker;
        };
    }

    @Override
    public String getTickerColor(String ticker) {
        return switch (ticker) {
            case TICKER_KMLM -> "green";
            case TICKER_SHY -> "gray";
            case TICKER_TLT -> "red";
            case TICKER_QQQ -> "blue";
            case TICKER_GOLD -> "yellow";
            case TICKER_SBR -> "purple";
            default -> "white";
        };
    }
}
