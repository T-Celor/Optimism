package com.optimism.backtest.domain.service;

import com.optimism.backtest.domain.model.*;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@ApplicationScoped
public class BacktestService {

    @Inject
    BacktestSimulator simulator;

    // CurrencyConverter is removed for now as its functionality needs to be re-evaluated
    // in the context of HistoricalPriceData and the new simulator API.
    // @Inject
    // CurrencyConverter currencyConverter;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE;

    @Transactional
    public BacktestResult runBacktest(CustomPortfolio portfolio, String startDateStr, String endDateStr) {
        LocalDate startDate = LocalDate.parse(startDateStr, DATE_FORMATTER);
        LocalDate endDate = LocalDate.parse(endDateStr, DATE_FORMATTER);

        // 1. Convert CustomPortfolio to BacktestStrategy
        BacktestStrategy strategy = createBacktestStrategy(portfolio);

        // 2. Load HistoricalPriceData for each asset
        Map<String, HistoricalPriceData> priceData = loadHistoricalPriceData(portfolio);

        // 3. Load Benchmark HistoricalPriceData (placeholder for now)
        HistoricalPriceData benchmark = loadBenchmarkPriceData();

        // 4. Run the back-test algorithm using the new simulator API
        BacktestMetrics resultMetrics = simulator.run(strategy, priceData, benchmark, startDate, endDate);

        // 5. Persist result
        BacktestResult br = new BacktestResult();
        br.portfolio = portfolio;
        br.cagr = BigDecimal.valueOf(resultMetrics.getCagr());
        br.volatility = BigDecimal.valueOf(resultMetrics.getVolatility());
        br.maxDrawdown = BigDecimal.valueOf(resultMetrics.getDrawdown());
        // Assuming timelineJson can be derived from resultMetrics or is no longer needed directly
        // For now, setting a placeholder or deriving from available metrics
        br.timelineJson = resultMetrics.getTimestamps().stream()
                .map(ts -> String.format("{\"timestamp\":%d, \"portfolioValue\":%f}", ts, resultMetrics.getValues().get(resultMetrics.getTimestamps().indexOf(ts))))
                .collect(Collectors.joining(",", "[", "]"));
        br.persist();
        return br;
    }

    public BacktestResult getResult(Long id) {
        return BacktestResult.findById(id);
    }

    /**
     * Converts a CustomPortfolio to a BacktestStrategy.
     * This is a placeholder implementation and needs to be fully developed
     * based on how CustomPortfolio maps to BacktestStrategy.
     */
    private BacktestStrategy createBacktestStrategy(CustomPortfolio portfolio) {
        // Default values for now. You'll need to map these from CustomPortfolio properties.
        float initialCapital = 10000.0f; // Example initial capital
        boolean accumulating = true; // Example
        BacktestStrategy.RebalanceFrequency rebalanceFrequency = BacktestStrategy.RebalanceFrequency.MONTHLY; // Example
        Float rebalanceThreshold = 0.05f; // Example
        boolean isRelativeThreshold = true; // Example

        // Assuming a single step for simplicity, you might need to create multiple steps
        // based on portfolio rebalancing rules or other criteria.
        List<BacktestStrategy.AssetAllocation> assetAllocations = portfolio.assets.stream()
                .map(asset -> new BacktestStrategy.AssetAllocation(asset.assetId, asset.weight.floatValue(), 1.0f)) // Assuming leverage 1.0
                .collect(Collectors.toList());

        // For now, using the current date as the start date for the strategy step.
        // This should ideally come from the portfolio or a configuration.
        LocalDate strategyStartDate = LocalDate.now(); // Placeholder

        BacktestStrategy.StrategyStep initialStep = new BacktestStrategy.StrategyStep(strategyStartDate, assetAllocations);

        return new BacktestStrategy(initialCapital, accumulating, Collections.singletonList(initialStep),
                rebalanceFrequency, rebalanceThreshold, isRelativeThreshold);
    }

    /**
     * Loads historical price data for the assets in the custom portfolio.
     * This is a placeholder and needs actual implementation to fetch data.
     */
    private Map<String, HistoricalPriceData> loadHistoricalPriceData(CustomPortfolio portfolio) {
        // Placeholder: Return an empty map or mock data for now.
        // In a real scenario, this would involve fetching data from a data source.
        Map<String, HistoricalPriceData> data = new HashMap<>();
        for (PortfolioAsset asset : portfolio.assets) {
            // You would fetch actual historical data here
            data.put(asset.assetId, new HistoricalPriceData(asset.assetId, Collections.emptyList(), Collections.emptyList()));
        }
        return data;
    }

    /**
     * Loads historical price data for the benchmark.
     * This is a placeholder and needs actual implementation to fetch benchmark data.
     */
    private HistoricalPriceData loadBenchmarkPriceData() {
        // Placeholder: Return empty data or mock data for a benchmark.
        // In a real scenario, this would fetch data for a specific benchmark (e.g., SPY).
        return new HistoricalPriceData("VTISIM", Collections.emptyList(), Collections.emptyList());
    }
}