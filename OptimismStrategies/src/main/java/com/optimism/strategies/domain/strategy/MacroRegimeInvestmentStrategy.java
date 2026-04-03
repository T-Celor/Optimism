package com.optimism.strategies.domain.strategy;

import jakarta.enterprise.context.ApplicationScoped;
import java.time.LocalDate;
import java.util.*;

@ApplicationScoped
public class MacroRegimeInvestmentStrategy implements InvestmentStrategy {

    private static final String SPY = "VTISIM";
    private static final String GLD = "GLDSIM";
    private static final String OIL = "USOILSIM";
    private static final String CASH = "SHYSIM";

    @Override
    public String getName() {
        return "Macro Regime Strategy";
    }

    @Override
    public String getAction() {
        return "Dynamic Allocation based on Ratios & Momentum";
    }

    @Override
    public String getExplanation() {
        return "Allocates between SPY, GLD, or CASH based on risk appetite (SPY/GLD ratio), momentum, and inflation pressure (OIL).";
    }

    @Override
    public Set<String> getRequiredAssetTickers() {
        return Set.of(SPY, GLD, OIL, getBenchmarkTicker());
    }

    @Override
    public Set<String> getTradableAssets() {
        return Set.of(SPY, GLD, CASH);
    }

    @Override
    public String getBenchmarkTicker() {
        return "SPY";
    }

    @Override
    public Map<String, Double> getDailyAllocations(LocalDate date, Map<String, Float> currentPrices, Map<String, TreeMap<LocalDate, Float>> historicalPrices) {
        // Logic implemented in MacroRegimeStrategyService for now to handle complex features like Z-Score and Volatility Targeting.
        // For unified backtesting via InvestmentStrategy interface, this would need a complete port of that logic.
        return Collections.emptyMap(); 
    }

    @Override
    public String getTickerDisplayName(String ticker) {
        if (OIL.equals(ticker)) return "OIL";
        return ticker;
    }

    @Override
    public String getTickerColor(String ticker) {
        return switch (ticker) {
            case SPY -> "blue";
            case GLD -> "yellow";
            case OIL -> "rose";
            default -> "slate";
        };
    }
}
