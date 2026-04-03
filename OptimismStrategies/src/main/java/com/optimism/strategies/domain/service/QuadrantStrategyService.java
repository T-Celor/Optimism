package com.optimism.strategies.domain.service;

import com.optimism.backtest.domain.model.BacktestStrategy;
import com.optimism.backtest.domain.service.BacktestApplicationService;
import com.optimism.indicators.quadrant.domain.model.QuadrantPoint;
import com.optimism.indicators.quadrant.domain.service.QuadrantService;
import com.optimism.indicators.threeyield.domain.service.ThreeYieldService;
import com.optimism.strategies.domain.model.BacktestResponseDTO;
import com.optimism.strategies.domain.strategy.QuadrantInvestmentStrategy;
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
public class QuadrantStrategyService {

    private static final Logger LOG = LoggerFactory.getLogger(QuadrantStrategyService.class);

    @Inject
    QuadrantService quadrantService;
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

        LOG.info("QuadrantStrategyService - Sequential cache warming start...");
        cache.clear();
        cacheDate = LocalDate.now();
        try {
            cache.put("1.0", calculate(1.0f).await().indefinitely());
            cache.put("2.0", calculate(2.0f).await().indefinitely());
            cache.put("3.0", calculate(3.0f).await().indefinitely());
            LOG.info("QuadrantStrategyService - Cache warmed successfully.");
        } catch (Exception e) {
            LOG.error("QuadrantStrategyService - Failed to warm cache", e);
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
        List<QuadrantPoint> quadrantHistory = quadrantService.calculateMatrix();
        QuadrantInvestmentStrategy strategy = new QuadrantInvestmentStrategy(quadrantHistory);
        TreeMap<LocalDate, String> signals = strategy.getSignals();

        if (signals.isEmpty()) return Uni.createFrom().item(BacktestResponseDTO.empty());

        List<BacktestStrategy.StrategyStep> steps = new ArrayList<>();
        signals.forEach((date, ticker) -> {
            steps.add(new BacktestStrategy.StrategyStep(date, List.of(new BacktestStrategy.AssetAllocation(ticker, 1.0, leverage))));
        });

        BacktestStrategy backtestStrategy = new BacktestStrategy(100f, false, steps, BacktestStrategy.RebalanceFrequency.NONE, null, false);
        
        return backtestService.runBacktest(backtestStrategy, strategy.getBenchmarkTicker(), null, null)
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
                                "Quadrant Portfolio",
                                "Economic Regime Rotation",
                                "Designed for pure macro regime rotation, this strategy seeks to optimize portfolio positioning across Inflation, Deflation, Growth, and Stagnation quadrants.",
                                "Highly adaptive across economic cycles; strong defensive characteristics during market downturns; systematic and data-driven.",
                                "Can incur higher transaction costs due to frequent rebalancing; dependent on accurate macro data reporting.",
                                "Currently evaluating global economic data to identify the prevailing quadrant and adjust asset exposures.",
                                strategy.getTickerDisplayName(lastAsset)
                            );

                            return BacktestResponseDTO.from(metrics, desc, macroHistory, mc);
                        }));
    }
}
