package com.optimism.strategies.domain.strategy;

import com.optimism.indicators.quadrant.domain.model.QuadrantPoint;
import com.optimism.strategies.domain.model.YieldHistoryPoint;

import java.time.LocalDate;
import java.util.*;

public class QuadrantInvestmentStrategy implements InvestmentStrategy {

    public static final String TICKER_EQUITIES = "QQQSIM";
    public static final String TICKER_BONDS = "TLTSIM";
    public static final String TICKER_GOLD = "GLDSIM";
    public static final String TICKER_CASH = "SHYSIM";
    public static final String BENCHMARK = "VTISIM";

    private final TreeMap<LocalDate, String> signals = new TreeMap<>();
    private final List<YieldHistoryPoint> rawMacroHistory = new ArrayList<>();

    public QuadrantInvestmentStrategy(List<QuadrantPoint> quadrantData) {
        processQuadrantData(quadrantData);
    }

    private void processQuadrantData(List<QuadrantPoint> quadrantData) {
        // Sort by date (they come reversed from GavekalMatrixService)
        List<QuadrantPoint> sorted = new ArrayList<>(quadrantData);
        sorted.sort(Comparator.comparing(QuadrantPoint::date));

        for (QuadrantPoint p : sorted) {
            LocalDate date = LocalDate.parse(p.date());
            
            // Map to YieldHistoryPoint for UI compatibility
            rawMacroHistory.add(new YieldHistoryPoint(date, Map.of(
                "DeltaGrowth", p.deltaGrowth(),
                "DeltaInflation", p.deltaInflation()
            )));

            // Signal Generation
            String signal;
            if (p.deltaGrowth() >= 0) {
                signal = (p.deltaInflation() >= 0) ? TICKER_GOLD : TICKER_EQUITIES;
            } else {
                signal = (p.deltaInflation() >= 0) ? TICKER_CASH : TICKER_BONDS;
            }
            // Signal at date D available for execution on D+1
            signals.put(date.plusDays(1), signal);
        }
    }

    @Override
    public String getName() {
        return "Quadrant Portfolio";
    }

    @Override
    public String getAction() {
        return "Regime Rotation";
    }

    @Override
    public String getExplanation() {
        return "Rotates between Equities, Bonds, Gold, and Cash based on 12-month momentum of Growth and Inflation, retrieved from the Macro Quadrant module.";
    }

    @Override
    public Set<String> getRequiredAssetTickers() {
        return Set.of(TICKER_EQUITIES, TICKER_BONDS, TICKER_GOLD, TICKER_CASH, BENCHMARK);
    }

    @Override
    public Set<String> getTradableAssets() {
        return Set.of(TICKER_EQUITIES, TICKER_BONDS, TICKER_GOLD, TICKER_CASH);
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
            case TICKER_EQUITIES -> "EQUITIES (QQQSIM)";
            case TICKER_BONDS -> "BONDS (TLTSIM)";
            case TICKER_GOLD -> "GOLD (GLDSIM)";
            case TICKER_CASH -> "CASH (SHYSIM)";
            case BENCHMARK -> "S&P 500 (VTISIM)";
            default -> ticker; 
        };
    }

    @Override
    public String getTickerColor(String ticker) {
        return switch(ticker) { 
            case TICKER_EQUITIES -> "blue"; 
            case TICKER_BONDS -> "green"; 
            case TICKER_GOLD -> "gold";
            case TICKER_CASH -> "gray";
            default -> "white"; 
        };
    }
    
    public List<YieldHistoryPoint> getRawMacroHistory() { return rawMacroHistory; }
    public TreeMap<LocalDate, String> getSignals() { return signals; }
}
