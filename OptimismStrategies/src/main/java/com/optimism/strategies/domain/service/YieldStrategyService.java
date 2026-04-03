package com.optimism.strategies.domain.service;

import com.optimism.backtest.domain.model.BacktestStrategy;
import com.optimism.backtest.domain.service.BacktestApplicationService;
import com.optimism.indicators.threeyield.domain.model.ThreeYieldPoint;
import com.optimism.indicators.threeyield.domain.service.ThreeYieldService;
import com.optimism.strategies.domain.model.BacktestResponseDTO;
import com.optimism.strategies.domain.strategy.ThreeYieldInvestmentStrategy;
import com.optimism.yahoo.infrastructure.loader.SimulatedDataLoader;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@ApplicationScoped
public class YieldStrategyService {

    private static final Logger LOG = LoggerFactory.getLogger(YieldStrategyService.class);

    @Inject ThreeYieldService threeYieldService;
    @Inject BacktestApplicationService backtestService;

    private final Map<String, BacktestResponseDTO> cache = new ConcurrentHashMap<>();
    private LocalDate cacheDate;

    private boolean isIndicatorWarmed = false;
    private boolean isSimulatedDataLoaded = false;

    public void onIndicatorWarmed(@Observes ThreeYieldService.ThreeYieldWarmedEvent ev) {
        isIndicatorWarmed = true;
        shouldReloadCache();
    }

    public void onSimulatedDataLoaded(@Observes SimulatedDataLoader.DataLoadedEvent ev) {
        isSimulatedDataLoaded = true;
        shouldReloadCache();
    }

    private void shouldReloadCache() {
        if (isIndicatorWarmed && isSimulatedDataLoaded) {
            reloadCache();
            isIndicatorWarmed = false;
            isSimulatedDataLoaded = false;
        }
    }

    public synchronized void reloadCache() {
        if (cacheDate != null && cacheDate.equals(LocalDate.now())) return;

        LOG.info("YieldStrategyService - Sequential cache warming start...");
        cache.clear();
        cacheDate = LocalDate.now();
        try {
            cache.put("1.0", calculate(1.0f).await().indefinitely());
            cache.put("2.0", calculate(2.0f).await().indefinitely());
            cache.put("3.0", calculate(3.0f).await().indefinitely());
            LOG.info("YieldStrategyService - Cache warmed successfully.");
        } catch (Exception e) {
            LOG.error("YieldStrategyService - Failed to warm cache", e);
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
        List<ThreeYieldPoint> yieldData = threeYieldService.calculate(5);
        ThreeYieldInvestmentStrategy strategy = new ThreeYieldInvestmentStrategy(yieldData);
        
        String benchmarkTicker = strategy.getBenchmarkTicker();

        List<BacktestStrategy.StrategyStep> steps = new ArrayList<>();
        TreeMap<LocalDate, String> signals = strategy.getSignals();
        if (signals.isEmpty()) return Uni.createFrom().item(BacktestResponseDTO.empty());

        signals.forEach((date, ticker) -> {
            List<BacktestStrategy.AssetAllocation> assets = List.of(new BacktestStrategy.AssetAllocation(ticker, 1.0, leverage));
            steps.add(new BacktestStrategy.StrategyStep(date, assets));
        });

        BacktestStrategy backtestStrategy = new BacktestStrategy(100f, false, steps, BacktestStrategy.RebalanceFrequency.NONE, null, false);
        
        return backtestService.runBacktest(backtestStrategy, benchmarkTicker, null, null)
                .flatMap(metrics -> backtestService.runMonteCarlo(backtestStrategy)
                        .map(mc -> {
                            String lastAsset = signals.lastEntry().getValue();
                            List<Map<String, Double>> macroHistory = strategy.getRawMacroHistory().stream()
                                .map(hp -> {
                                    Map<String, Double> point = new HashMap<>(hp.seriesValues());
                                    point.put("timestamp", (double) hp.date().atStartOfDay(ZoneOffset.UTC).toEpochSecond());
                                    return point;
                                }).toList();

                            BacktestResponseDTO.StrategyDescriptionDTO desc = new BacktestResponseDTO.StrategyDescriptionDTO(
                                "Three Yield",
                                "Tactical Asset Allocation",
                                "Aims for robust capital appreciation with reduced volatility by dynamically allocating across equities, long-term bonds, and gold based on macro signals.",
                                "Offers significant drawdown protection; provides inflation hedging; adapts to changing interest rate environments.",
                                "May underperform during strong, sustained bull markets; requires consistent monitoring of macro indicators.",
                                "Currently analyzing macro-economic conditions (10Y-2Y Spread, Real 20Y Yield, Inflation Premium) to determine optimal asset allocation.",
                                strategy.getTickerDisplayName(lastAsset)
                            );

                            return BacktestResponseDTO.from(metrics, desc, macroHistory, mc);
                        }));
    }
}
