package com.optimism.backtest.domain.service;

import com.optimism.backtest.domain.model.BacktestStrategy;
import com.optimism.backtest.domain.model.MonteCarloSimulation;
import com.optimism.yahoo.domain.service.FinanceCalculator;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@ApplicationScoped
public class MonteCarloSimulator {

    private static final int BLOCK_SIZE = 5; // Professional Block Bootstrapping (5-day blocks)

    public MonteCarloSimulation run(BacktestStrategy strategy, List<Float> historicalValues, int simulations, int horizonDays) {
        List<Double> dailyReturns = FinanceCalculator.calculateDailyReturns(historicalValues);
        if (dailyReturns.size() < BLOCK_SIZE) return null;

        double initialCapital = strategy.getInitialCapital();
        double years = horizonDays / 252.0;

        List<SimulationResult> results = IntStream.range(0, simulations)
                .parallel()
                .mapToObj(i -> simulatePath(initialCapital, dailyReturns, horizonDays))
                .collect(Collectors.toList());

        List<Double> finalValues = results.stream().map(r -> r.finalValue).sorted().collect(Collectors.toList());
        List<Double> cagrs = results.stream().map(r -> calculateCAGR(initialCapital, r.finalValue, years)).sorted().collect(Collectors.toList());
        List<Double> drawdowns = results.stream().map(r -> r.maxDrawdown).sorted().collect(Collectors.toList());

        return new MonteCarloSimulation(
            simulations,
            horizonDays,
            finalValues,
            cagrs,
            drawdowns,
            getPercentile(finalValues, 0.05),
            getPercentile(finalValues, 0.50),
            getPercentile(finalValues, 0.95),
            getPercentile(cagrs, 0.05),
            getPercentile(cagrs, 0.50),
            getPercentile(cagrs, 0.95),
            getPercentile(drawdowns, 0.05),
            getPercentile(drawdowns, 0.50),
            getPercentile(drawdowns, 0.95),
            cagrs.stream().mapToDouble(Double::doubleValue).average().orElse(0),
            drawdowns.stream().mapToDouble(Double::doubleValue).average().orElse(0)
        );
    }

    private SimulationResult simulatePath(double initialCapital, List<Double> returns, int horizonDays) {
        double value = initialCapital;
        double peak = initialCapital;
        double maxDrawdown = 0;
        int returnsSize = returns.size();
        
        for (int day = 0; day < horizonDays; ) {
            int blockStart = ThreadLocalRandom.current().nextInt(0, Math.max(1, returnsSize - BLOCK_SIZE));
            
            for (int j = 0; j < BLOCK_SIZE && day < horizonDays; j++, day++) {
                value *= (1.0 + returns.get(Math.min(blockStart + j, returnsSize - 1)));
                if (value > peak) peak = value;
                double dd = (peak - value) / peak;
                if (dd > maxDrawdown) maxDrawdown = dd;
            }
            
            if (value <= 0.01) {
                value = 0;
                maxDrawdown = 1.0;
                break;
            }
        }
        return new SimulationResult(value, maxDrawdown);
    }

    private double getPercentile(List<Double> sortedValues, double percentile) {
        int index = (int) Math.round(sortedValues.size() * percentile);
        index = Math.max(0, Math.min(sortedValues.size() - 1, index));
        return sortedValues.get(index);
    }

    private double calculateCAGR(double start, double end, double years) {
        if (start <= 0 || end <= 0 || years <= 0) return 0;
        return Math.pow(end / start, 1.0 / years) - 1.0;
    }

    private record SimulationResult(double finalValue, double maxDrawdown) {}
}
