package com.optimism.strategies.domain.strategy;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class ALMAT100BTCSIMInvestmentStrategy implements InvestmentStrategy {

    public static final String TICKER_KMLM = "KMLMSIM";
    public static final String TICKER_SHY = "SHYSIM";
    public static final String TICKER_TLT = "TLTSIM";
    public static final String TICKER_QQQ = "QQQSIM";
    public static final String TICKER_GOLD = "GLDSIM";
    public static final String TICKER_SBR = "SBRSIM";
    public static final String TICKER_BTCSIM = "BTCSIM";
    public static final String BENCHMARK = "VTISIM";

    private final double leverageFactor;

    // Specific weights for this strategy
    private static final double TLT_WEIGHT = 0.10;    // 10%
    private static final double KMLM_WEIGHT = 0.20;    // 20%
    private static final double OTHER_ASSET_WEIGHT = 0.14; //14%

    public ALMAT100BTCSIMInvestmentStrategy() {
        this(3.0); // Default leverage factor
    }

    public ALMAT100BTCSIMInvestmentStrategy(double leverageFactor) {
        this.leverageFactor = leverageFactor;
    }

    @Override
    public String getName() {
        return "Adaptive Leveraged Multi-Asset + Bitcoin (ALMAT-BTC)";
    }

    @Override
    public String getAction() {
        return "Maintain specific weighting, rebalance on 100% relative divergence.";
    }

    @Override
    public String getExplanation() {
        return "A multi-asset portfolio combining defensive, growth, inflation-hedge, true diversifier exposures, and a 12% allocation to Bitcoin, with selective " + (int)leverageFactor + "x leverage on higher-conviction assets. Rebalances only when any single asset has outperformed the total portfolio by more than 100% on a relative basis.";
    }

    @Override
    public Set<String> getRequiredAssetTickers() {
        return Set.of(TICKER_KMLM, TICKER_SHY, TICKER_TLT, TICKER_QQQ, TICKER_GOLD, TICKER_SBR, TICKER_BTCSIM, BENCHMARK);
    }

    @Override
    public Set<String> getTradableAssets() {
        return Set.of(TICKER_KMLM, TICKER_SHY, TICKER_TLT, TICKER_QQQ, TICKER_GOLD, TICKER_SBR, TICKER_BTCSIM);
    }

    @Override
    public String getBenchmarkTicker() {
        return BENCHMARK;
    }

    @Override
    public Map<String, Double> getDailyAllocations(LocalDate date, Map<String, Float> currentPrices, Map<String, java.util.TreeMap<LocalDate, Float>> historicalPrices) {
        return Map.of(
                TICKER_KMLM, KMLM_WEIGHT,
                TICKER_SHY, OTHER_ASSET_WEIGHT,
                TICKER_TLT, TLT_WEIGHT,
                TICKER_QQQ, OTHER_ASSET_WEIGHT,
                TICKER_GOLD, OTHER_ASSET_WEIGHT,
                TICKER_SBR, OTHER_ASSET_WEIGHT,
                TICKER_BTCSIM, OTHER_ASSET_WEIGHT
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
            case TICKER_BTCSIM -> "Bitcoin (BTCSIM)";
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
            case TICKER_BTCSIM -> "orange";
            default -> "white";
        };
    }
}
