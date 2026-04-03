package com.optimism.strategies.domain.service;

import com.optimism.backtest.domain.model.BacktestStrategy;
import com.optimism.backtest.domain.model.HistoricalPriceData;
import com.optimism.backtest.domain.port.PriceDataProvider;
import com.optimism.backtest.domain.service.BacktestApplicationService;
import com.optimism.strategies.domain.model.BacktestResponseDTO;
import com.optimism.strategies.domain.strategy.TrendTimedInvestmentStrategy;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@ApplicationScoped
public class TrendTimedStrategyService {

    private static final Logger LOG = LoggerFactory.getLogger(TrendTimedStrategyService.class);

    @Inject BacktestApplicationService backtestService;
    @Inject PriceDataProvider priceDataProvider;

    private final Map<String, BacktestResponseDTO> cache = new ConcurrentHashMap<>();
    private LocalDate cacheDate;

    private void shouldReloadCache() {
        reloadCache();
    }

    public synchronized void reloadCache() {
        if (cacheDate != null && cacheDate.equals(LocalDate.now())) return;

        LOG.info("TrendTimedStrategyService - Cache warming start...");
        cache.clear();
        cacheDate = LocalDate.now();
        try {
            cache.put("1.0", calculate(1.0f).await().indefinitely());
            cache.put("2.0", calculate(2.0f).await().indefinitely());
            cache.put("3.0", calculate(3.0f).await().indefinitely());
            LOG.info("TrendTimedStrategyService - Cache warmed successfully.");
        } catch (Exception e) {
            LOG.error("TrendTimedStrategyService - Failed to warm cache", e);
            cacheDate = null;
        }
    }

    public Uni<BacktestResponseDTO> calculateCached(float leverage) {
        if (cacheDate == null || !cacheDate.equals(LocalDate.now())) {
            reloadCache();
        }
        String key = String.valueOf(leverage);
        if (cache.containsKey(key)) {
            return Uni.createFrom().item(cache.get(key));
        }
        return calculate(leverage);
    }

    public Uni<BacktestResponseDTO> calculate(float leverage) {
        TrendTimedInvestmentStrategy strategy = new TrendTimedInvestmentStrategy();
        String benchmarkTicker = strategy.getBenchmarkTicker();
        Set<String> requiredTickers = strategy.getRequiredAssetTickers();

        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusYears(5);

        LOG.info("TrendTimedStrategyService - Starting calculation for leverage: {} from {} to {}", leverage, startDate, endDate);

        return Multi.createFrom().iterable(requiredTickers)
                .onItem().transformToUni(ticker -> {
                    LOG.debug("TrendTimedStrategyService - Fetching data for ticker: {}", ticker);
                    return priceDataProvider.getPriceData(ticker, false, startDate.minusDays(300), endDate);
                })
                .concatenate()
                .filter(Objects::nonNull)
                .collect().asMap(HistoricalPriceData::ticker)
                .flatMap(dataMap -> {
                    LOG.info("TrendTimedStrategyService - Fetched historical data for {} tickers.", dataMap.size());
                    if (dataMap.isEmpty()) {
                        LOG.warn("TrendTimedStrategyService - No historical data fetched. Returning empty response.");
                        return Uni.createFrom().item(BacktestResponseDTO.empty());
                    }

                    Map<String, TreeMap<LocalDate, Float>> historicalPrices = new HashMap<>();
                    dataMap.forEach((ticker, histData) -> {
                        TreeMap<LocalDate, Float> prices = new TreeMap<>();
                        List<Long> timestamps = histData.timestamps();
                        List<Float> values = histData.values();

                        for (int i = 0; i < timestamps.size(); i++) {
                            LocalDate date = Instant.ofEpochSecond(timestamps.get(i)).atZone(ZoneId.systemDefault()).toLocalDate();
                            prices.put(date, values.get(i));
                        }
                        historicalPrices.put(ticker, prices);
                        LOG.debug("TrendTimedStrategyService - Processed {} data points for ticker: {}", prices.size(), ticker);
                    });

                    List<BacktestStrategy.StrategyStep> steps = new ArrayList<>();
                    String lastAllocatedAsset = "CASH";
                    int allocationsCount = 0;

                    for (LocalDate currentDate = startDate; !currentDate.isAfter(endDate); currentDate = currentDate.plusDays(1)) {
                        final LocalDate finalCurrentDate = currentDate;

                        Map<String, Float> currentPrices = new HashMap<>();
                        boolean allCurrentPricesFound = true;
                        for (String ticker : requiredTickers) {
                            TreeMap<LocalDate, Float> tickerHistory = historicalPrices.get(ticker);
                            if (tickerHistory != null) {
                                LocalDate actualDate = tickerHistory.floorKey(finalCurrentDate);
                                if (actualDate != null) {
                                    currentPrices.put(ticker, tickerHistory.get(actualDate));
                                } else {
                                    allCurrentPricesFound = false;
                                    LOG.trace("TrendTimedStrategyService - No price found for {} on or before {}", ticker, finalCurrentDate);
                                    break; // Skip this date if any required ticker is missing
                                }
                            } else {
                                allCurrentPricesFound = false;
                                LOG.trace("TrendTimedStrategyService - No historical data map for ticker: {}", ticker);
                                break; // Skip this date if historical data map is missing
                            }
                        }

                        if (!allCurrentPricesFound) {
                            LOG.trace("TrendTimedStrategyService - Skipping {} due to missing current prices for required tickers.", finalCurrentDate);
                            continue;
                        }
                        
                        // Check if all required tickers have enough historical data for calculations on this specific date
                        if (!strategy.hasEnoughData(finalCurrentDate, historicalPrices)) {
                            LOG.trace("TrendTimedStrategyService - Skipping {} due to insufficient historical data for strategy calculations.", finalCurrentDate);
                            continue;
                        }

                        Map<String, Double> dailyAllocations = strategy.getDailyAllocations(finalCurrentDate, currentPrices, historicalPrices);

                        if (!dailyAllocations.isEmpty()) {
                            allocationsCount++;
                            List<BacktestStrategy.AssetAllocation> assetAllocations = dailyAllocations.entrySet().stream()
                                    .map(entry -> new BacktestStrategy.AssetAllocation(entry.getKey(), entry.getValue(), leverage))
                                    .collect(Collectors.toList());
                            steps.add(new BacktestStrategy.StrategyStep(finalCurrentDate, assetAllocations));
                            lastAllocatedAsset = dailyAllocations.keySet().iterator().next(); // Assuming single asset allocation
                            LOG.debug("TrendTimedStrategyService - {} - Allocated: {}", finalCurrentDate, dailyAllocations);
                        } else {
                            LOG.debug("TrendTimedStrategyService - {} - No allocation returned by strategy. Defaulting to CASH.", finalCurrentDate);
                            // If strategy returns empty, explicitly allocate to CASH
                            steps.add(new BacktestStrategy.StrategyStep(finalCurrentDate, List.of(new BacktestStrategy.AssetAllocation("CASH", 1.0, leverage))));
                            lastAllocatedAsset = "CASH";
                        }
                    }

                    LOG.info("TrendTimedStrategyService - Generated {} strategy steps with {} non-empty allocations.", steps.size(), allocationsCount);

                    if (steps.isEmpty()) {
                        LOG.warn("TrendTimedStrategyService - No strategy steps generated. Returning empty response.");
                        return Uni.createFrom().item(BacktestResponseDTO.empty());
                    }

                    // RebalanceFrequency changed to DAILY
                    BacktestStrategy backtestStrategy = new BacktestStrategy(100f, false, steps, BacktestStrategy.RebalanceFrequency.NONE, null, false);
                    
                    String finalLastAllocatedAsset = lastAllocatedAsset;
                    return backtestService.runBacktest(backtestStrategy, benchmarkTicker, startDate, endDate)
                            .flatMap(metrics -> backtestService.runMonteCarlo(backtestStrategy)
                                    .map(mc -> {
                                        BacktestResponseDTO.StrategyDescriptionDTO desc = new BacktestResponseDTO.StrategyDescriptionDTO(
                                            strategy.getName(),
                                            "Trend Following",
                                            strategy.getAction(),
                                            "Out-of-sample edge: ~63% annualized return vs ~19% SPY, higher Sharpe (~1.08) and Calmar (~2.08). Taps tech rallies, uses risk-off hedges. More upside per unit risk, but larger drawdowns—aimed at stronger long-term growth.",
                                            "Larger drawdowns than some other strategies; performance depends on market trends.",
                                            "Currently allocating based on trend signals and market regime.",
                                            strategy.getTickerDisplayName(finalLastAllocatedAsset)
                                        );
                                        LOG.info("TrendTimedStrategyService - Backtest and Monte Carlo completed successfully.");
                                        return BacktestResponseDTO.from(metrics, desc, Collections.emptyList(), mc);
                                    }));
                });
    }
}
