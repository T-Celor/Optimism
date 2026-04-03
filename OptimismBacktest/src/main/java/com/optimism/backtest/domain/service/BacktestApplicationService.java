package com.optimism.backtest.domain.service;

import com.optimism.backtest.domain.model.BacktestMetrics;
import com.optimism.backtest.domain.model.BacktestParams;
import com.optimism.backtest.domain.model.BacktestStrategy;
import com.optimism.backtest.domain.model.HistoricalPriceData;
import com.optimism.backtest.domain.model.MonteCarloSimulation;
import com.optimism.backtest.domain.port.PriceDataProvider;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@ApplicationScoped
public class BacktestApplicationService {

    private static final String DEFAULT_BENCHMARK = "VTISIM";

    @Inject
    PriceDataProvider priceDataProvider;

    @Inject
    BacktestSimulator simulator;

    @Inject
    MonteCarloSimulator monteCarloSimulator;

    public Uni<BacktestMetrics> runBacktest(BacktestParams params, LocalDate startDate, LocalDate endDate) {
        List<BacktestStrategy.StrategyStep> steps = params.steps.stream()
                .map(s -> new BacktestStrategy.StrategyStep(s.startDate(), s.assets()))
                .collect(Collectors.toList());

        BacktestStrategy strategy = new BacktestStrategy(
                params.initialCapital,
                params.accumulating,
                steps,
                params.rebalanceFrequency,
                params.rebalanceThreshold,
                params.isRelativeThreshold
        );

        return runBacktest(strategy, params.benchmarkTicker, startDate, endDate);
    }

    public Uni<BacktestMetrics> runBacktest(BacktestStrategy strategy, String benchmarkTicker, LocalDate startDate, LocalDate endDate) {
        String bench = benchmarkTicker != null ? benchmarkTicker : DEFAULT_BENCHMARK;
        Set<String> tickers = strategy.getAllTickers();
        tickers.add(bench);

        LocalDate strategyStart = strategy.getStartDate();
        final LocalDate dataStart = (startDate != null && startDate.isBefore(strategyStart)) ? startDate : strategyStart;
        final LocalDate dataEnd = endDate != null ? endDate : LocalDate.now();

        return Multi.createFrom().iterable(tickers)
                .onItem().transformToUni(ticker -> fetchPriceData(ticker, strategy.isAccumulating(), dataStart, dataEnd))
                .concatenate()
                .filter(java.util.Objects::nonNull)
                .collect().asMap(HistoricalPriceData::ticker)
                .map(dataMap -> simulator.run(strategy, dataMap, dataMap.get(bench), startDate, endDate));
    }

    private Uni<HistoricalPriceData> fetchPriceData(String ticker, boolean accumulating, LocalDate start, LocalDate end) {
        return priceDataProvider.getPriceData(ticker, accumulating, start, end)
                .onFailure().recoverWithItem(() -> null);
    }

    public Uni<MonteCarloSimulation> runMonteCarlo(BacktestStrategy strategy) {
        return runBacktest(strategy, DEFAULT_BENCHMARK, null, null)
                .map(res -> monteCarloSimulator.run(strategy, res.getValues(), 5000, res.getValues().size()));
    }


    public Uni<MonteCarloSimulation> runMonteCarlo(BacktestStrategy strategy, int simulations, int horizonDays) {
        return runBacktest(strategy, DEFAULT_BENCHMARK, null, null)
                .map(res -> monteCarloSimulator.run(strategy, res.getValues(), simulations, horizonDays));
    }
}
