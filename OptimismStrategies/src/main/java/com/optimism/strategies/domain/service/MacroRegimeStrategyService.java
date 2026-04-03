package com.optimism.strategies.domain.service;

import com.optimism.backtest.domain.model.BacktestMetrics;
import com.optimism.backtest.domain.model.BacktestStrategy;
import com.optimism.backtest.domain.service.BacktestApplicationService;
import com.optimism.strategies.domain.model.BacktestResponseDTO;
import com.optimism.yahoo.domain.model.StockData;
import com.optimism.yahoo.domain.port.StockDataSource;
import com.optimism.yahoo.infrastructure.loader.SimulatedDataLoader;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.*;

@ApplicationScoped
public class MacroRegimeStrategyService {

    private static final Logger LOG = LoggerFactory.getLogger(MacroRegimeStrategyService.class);

    @Inject StockDataSource stockDataSource;
    @Inject BacktestApplicationService backtestService;

    private static final String SPY = "VTISIM";
    private static final String GLD = "GLDSIM";
    private static final String OIL = "USOILSIM";
    private static final String SHY = "SHYSIM";
    
    private static final int SMA_PERIOD = 7; // User requested SMA 7

    private Map<Integer, BacktestResponseDTO> cache = new HashMap<>();
    private LocalDate cacheDate;

    public void onDataLoaded(@Observes SimulatedDataLoader.DataLoadedEvent ev) {
        reloadCache();
    }

    private synchronized void reloadCache() {
        LOG.info("MacroRegimeStrategyService - Warming cache...");
        cache.clear();
        try {
            for (int lev = 1; lev <= 3; lev++) {
                cache.put(lev, calculate(lev).await().indefinitely());
            }
            cacheDate = LocalDate.now();
        } catch (Exception e) {
            LOG.error("MacroRegimeStrategyService - Cache warming failed", e);
        }
    }

    public Uni<BacktestResponseDTO> calculateCached(int leverage) {
        if (cache.isEmpty() || !LocalDate.now().equals(cacheDate)) {
            reloadCache();
        }
        return Uni.createFrom().item(cache.getOrDefault(leverage, BacktestResponseDTO.empty()));
    }

    public Uni<BacktestResponseDTO> calculate(int leverage) {
        return Uni.combine().all().unis(
                stockDataSource.getStockData(SPY, true),
                stockDataSource.getStockData(GLD, true),
                stockDataSource.getStockData(OIL, true),
                stockDataSource.getStockData(SHY, true)
        ).asTuple().flatMap(tuple -> {
            StockData spy = tuple.getItem1();
            StockData gld = tuple.getItem2();
            StockData oil = tuple.getItem3();
            StockData shy = tuple.getItem4();

            if (spy == null || gld == null || oil == null || shy == null || spy.getValues().isEmpty()) {
                return Uni.createFrom().item(BacktestResponseDTO.empty());
            }

            return runBacktest(spy, gld, oil, shy, leverage);
        });
    }

    private Uni<BacktestResponseDTO> runBacktest(StockData spy, StockData gld, StockData oil, StockData shy, int leverage) {
        Map<LocalDate, Float> spyMap = toMap(spy);
        Map<LocalDate, Float> gldMap = toMap(gld);
        Map<LocalDate, Float> oilMap = toMap(oil);
        Map<LocalDate, Float> shyMap = toMap(shy);

        List<LocalDate> allDates = new ArrayList<>(spyMap.keySet());
        Collections.sort(allDates);
        
        // Calculate SMA 7 for VTISIM to use as a simple trend filter (Known to work for low drawdown)
        Map<LocalDate, Double> spySMA = calculateSMA(spyMap, allDates, SMA_PERIOD);

        List<BacktestStrategy.StrategyStep> steps = new ArrayList<>();

        for (int i = 0; i < allDates.size(); i++) {
            LocalDate date = allDates.get(i);
            
            // Weekly rebalance for a "simple" and responsive approach
            if (i > 0 && i % 5 != 0) continue;

            double currentPrice = spyMap.get(date);
            double sma = spySMA.getOrDefault(date, 0.0);

            String targetAsset;
            if (currentPrice > sma && sma > 0) {
                // Above SMA 7: Risk-On. Pick leader between SPY and GLD for diversification
                // Simple logic: if Equities are trending, stay in Equities.
                targetAsset = SPY;
            } else {
                // Below SMA 7: Risk-Off. Defensive rotation to SHY (Cash Proxy)
                targetAsset = SHY;
            }

            steps.add(new BacktestStrategy.StrategyStep(date, List.of(new BacktestStrategy.AssetAllocation(targetAsset, 1.0, (float)leverage))));
        }

        BacktestStrategy backtestStrategy = new BacktestStrategy(100f, false, steps, BacktestStrategy.RebalanceFrequency.QUARTERLY, 1.0f, true);

        return backtestService.runBacktest(backtestStrategy, SPY, null, null)
                .flatMap(metrics -> backtestService.runMonteCarlo(backtestStrategy)
                        .map(mc -> {
                            BacktestResponseDTO.StrategyDescriptionDTO desc = new BacktestResponseDTO.StrategyDescriptionDTO(
                                    "Macro Regime Trend",
                                    "Systematic Trend Advisory",
                                    "High-reliability strategy using a 7-period SMA filter on Global Equities. It remains invested in broad markets during uptrends and rotates to SHY (Short-Term Treasuries) during downtrends to minimize drawdowns.",
                                    "Significant drawdown reduction; low complexity; high consistency; uses short-term treasuries as a safety net.",
                                    "May miss early stages of a recovery; frequent rebalancing in choppy markets.",
                                    "Monitoring price relative to the 7-period trend to maintain defensive or aggressive posture.",
                                    "TREND"
                            );
                            return BacktestResponseDTO.from(metrics, desc, Collections.emptyList(), mc);
                        }));
    }

    private Map<LocalDate, Float> toMap(StockData d) {
        Map<LocalDate, Float> map = new TreeMap<>();
        for (int i = 0; i < d.getTimestamps().size(); i++) {
            map.put(Instant.ofEpochSecond(d.getTimestamps().get(i)).atZone(ZoneOffset.UTC).toLocalDate(), d.getValues().get(i));
        }
        return map;
    }

    private Map<LocalDate, Double> calculateSMA(Map<LocalDate, Float> prices, List<LocalDate> sortedDates, int period) {
        Map<LocalDate, Double> smaMap = new HashMap<>();
        for (int i = 0; i < sortedDates.size(); i++) {
            if (i < period - 1) continue;
            double sum = 0;
            for (int j = 0; j < period; j++) {
                sum += prices.get(sortedDates.get(i - j));
            }
            smaMap.put(sortedDates.get(i), sum / period);
        }
        return smaMap;
    }
}
