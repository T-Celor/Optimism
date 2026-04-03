package com.optimism.strategies.domain.strategy;

import com.optimism.indicators.threeyield.domain.model.ThreeYieldPoint;
import com.optimism.strategies.domain.model.YieldHistoryPoint;

import java.time.LocalDate;
import java.util.*;

public class ThreeYieldInvestmentStrategy implements InvestmentStrategy {

    public static final String TICKER_GOLD = "GLDSIM";
    public static final String TICKER_BONDS = "TLTSIM";
    public static final String TICKER_EQUITIES = "QQQSIM";
    public static final String BENCHMARK = "VTISIM";

    private final TreeMap<LocalDate, String> signals = new TreeMap<>();
    private final List<YieldHistoryPoint> rawMacroHistory = new ArrayList<>();

    public ThreeYieldInvestmentStrategy(List<ThreeYieldPoint> yieldData) {
        processYieldData(yieldData);
    }

    private void processYieldData(List<ThreeYieldPoint> yieldData) {
        // Data usually arrives reversed from indicator service
        List<ThreeYieldPoint> sorted = new ArrayList<>(yieldData);
        sorted.sort(Comparator.comparing(ThreeYieldPoint::date));

        for (ThreeYieldPoint p : sorted) {
            LocalDate date = LocalDate.parse(p.date());

            // Map to YieldHistoryPoint for UI compatibility
            rawMacroHistory.add(new YieldHistoryPoint(date, Map.of(
                "T10YIE-T10Y2Y", p.inflationExpectation(),
                "DFII20", p.realYield(),
                "T10Y2Y", p.yieldCurve()
            )));

            // Signal Generation (Already calculated in indicator service)
            String signal = switch (p.signal()) {
                case "GOLD" -> TICKER_GOLD;
                case "BONDS" -> TICKER_BONDS;
                case "EQUITIES" -> TICKER_EQUITIES;
                default -> TICKER_EQUITIES;
            };

            // The signal generated at date 'D' is only available for execution on date 'D+1'
            signals.put(date.plusDays(1), signal);
        }
    }

    @Override
    public String getName() {
        return "Three-Yield Tactical Strategy";
    }

    @Override
    public String getAction() {
        return "Dynamic Action";
    }

    @Override
    public String getExplanation() {
        return "This strategy rotates 100% of the portfolio into the asset class corresponding to the highest yielding macro indicator. It capitalizes on shifting economic regimes by monitoring real yields, inflation expectations, and the yield curve shape.";
    }

    @Override
    public Set<String> getRequiredAssetTickers() {
        return Set.of(TICKER_GOLD, TICKER_BONDS, TICKER_EQUITIES, BENCHMARK);
    }

    @Override
    public Set<String> getTradableAssets() {
        return Set.of(TICKER_GOLD, TICKER_BONDS, TICKER_EQUITIES);
    }

    @Override
    public String getBenchmarkTicker() {
        return BENCHMARK;
    }

    @Override
    public Map<String, Double> getDailyAllocations(LocalDate date, Map<String, Float> currentPrices, Map<String, TreeMap<LocalDate, Float>> historicalPrices) {
        Map.Entry<LocalDate, String> signalEntry = signals.floorEntry(date);
        String targetAsset = (signalEntry != null) ? signalEntry.getValue() : TICKER_EQUITIES;
        return Map.of(targetAsset, 1.0);
    }

    @Override
    public String getTickerDisplayName(String ticker) {
        return switch(ticker) {
            case TICKER_GOLD -> "GOLD (GLDSIM)";
            case TICKER_BONDS -> "BONDS (TLTSIM)";
            case TICKER_EQUITIES -> "EQUITIES (QQQSIM)";
            case BENCHMARK -> "S&P 500 (VTISIM)";
            default -> ticker;
        };
    }

    @Override
    public String getTickerColor(String ticker) {
        return switch(ticker) {
            case TICKER_GOLD -> "red";
            case TICKER_BONDS -> "green";
            case TICKER_EQUITIES -> "blue";
            default -> "gray";
        };
    }

    public List<YieldHistoryPoint> getRawMacroHistory() { return rawMacroHistory; }

    public TreeMap<LocalDate, String> getSignals() { return signals; }
}
