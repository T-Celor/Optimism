package com.optimism.strategies.domain.service;

import com.optimism.backtest.domain.model.BacktestMetrics;
import com.optimism.backtest.domain.model.BacktestStrategy;
import com.optimism.backtest.domain.service.BacktestApplicationService;
import com.optimism.strategies.domain.model.BacktestResponseDTO;
import com.optimism.strategies.domain.strategy.BarbellPortfolioInvestmentStrategy;
import com.optimism.yahoo.infrastructure.loader.SimulatedDataLoader;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@ApplicationScoped
public class BarbellPortfolioService {

    private static final Logger LOG = LoggerFactory.getLogger(BarbellPortfolioService.class);

    @Inject BacktestApplicationService backtestService;

    private final Map<String, BacktestResponseDTO> cache = new ConcurrentHashMap<>();
    private LocalDate cacheDate;

    public void reloadCacheByManagement(@Observes SimulatedDataLoader.DataLoadedEvent ev) {
        reloadCache();
    }

    private synchronized void reloadCache() {
        if (cacheDate != null && cacheDate.equals(LocalDate.now())) return;

        LOG.info("BarbellPortfolioService - Cache warming...");
        cache.clear();
        cacheDate = LocalDate.now();
        try {
            cache.put("1.0", calculate(1.0f).await().indefinitely());
            cache.put("2.0", calculate(2.0f).await().indefinitely());
            cache.put("3.0", calculate(3.0f).await().indefinitely());
            LOG.info("BarbellPortfolioService - Cache warmed successfully.");
        } catch (Exception e) {
            LOG.error("BarbellPortfolioService - Failed to warm cache", e);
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
        BarbellPortfolioInvestmentStrategy strategy = new BarbellPortfolioInvestmentStrategy(leverage);
        
        LocalDate startDate = LocalDate.of(1900, 1, 1);
        Map<String, Double> allocations = strategy.getDailyAllocations(startDate, Map.of(), Map.of());
        
        List<BacktestStrategy.AssetAllocation> assets = allocations.entrySet().stream()
                .map(e -> new BacktestStrategy.AssetAllocation(e.getKey(), e.getValue(), strategy.getLeverageForTicker(e.getKey())))
                .toList();

        BacktestStrategy.StrategyStep step = new BacktestStrategy.StrategyStep(startDate, assets);
        BacktestStrategy backtestStrategy = new BacktestStrategy(100f, false, List.of(step), BacktestStrategy.RebalanceFrequency.NONE, 1.0f, true);

        return backtestService.runBacktest(backtestStrategy, strategy.getBenchmarkTicker(), null, null)
                .flatMap(metrics -> backtestService.runMonteCarlo(backtestStrategy)
                        .map(mc -> {
                            BacktestResponseDTO.StrategyDescriptionDTO desc = new BacktestResponseDTO.StrategyDescriptionDTO(
                                "Barbell Portfolio",
                                "Barbell Portfolio",
                                "A barbell strategy focusing on a mix of safe and risky assets for balanced growth and protection.",
                                "Diversification across different asset classes; potential for growth with risk management.",
                                "Market volatility can impact performance; requires rebalancing.",
                                "Equally weighted across SHYSIM, XLKSIM, XLVSIM, XLPSIM, TLTSIM, and GLDSIM, with leverage applied to all except SHYSIM.",
                                "BARBELL"
                            );
                            return BacktestResponseDTO.from(metrics, desc, Collections.emptyList(), mc);
                        }));
    }
}
