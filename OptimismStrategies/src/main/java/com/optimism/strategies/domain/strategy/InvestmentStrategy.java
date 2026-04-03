package com.optimism.strategies.domain.strategy;

import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public interface InvestmentStrategy {
    String getName();
    String getAction();
    String getExplanation();

    /**
     * Returns a set of all stock tickers (including the benchmark) that this strategy requires data for.
     */
    Set<String> getRequiredAssetTickers();

    /**
     * Returns a set of tickers that the strategy actively trades or allocates to.
     */
    Set<String> getTradableAssets();

    /**
     * Returns the ticker symbol for the benchmark asset used by this strategy.
     */
    String getBenchmarkTicker();

    /**
     * Given a specific date and current market data, returns the target allocation for each tradable asset.
     */
    Map<String, Double> getDailyAllocations(LocalDate date, Map<String, Float> currentPrices, Map<String, TreeMap<LocalDate, Float>> historicalPrices);

    String getTickerDisplayName(String ticker);
    String getTickerColor(String ticker);
}
