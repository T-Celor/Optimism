package com.optimism.backtest.domain.model;

import com.optimism.yahoo.domain.service.FinanceCalculator;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class BacktestMetrics {
    private final List<Long> timestamps;
    private final List<Float> values;
    private final List<Float> benchmarkValues;
    private final List<RotationEvent> rebalanceEvents;
    private final List<Map<String, Double>> distribution;
    private final List<Map<String, Double>> strategyHistory; 

    private final float startValue;
    private final float endValue;
    private final float cagr;
    private final float volatility;
    private final float drawdown;
    private final float sharpeRatio;
    private final float recoveryRatio;
    private final float totalReturn;

    public record RotationEvent(long timestamp, String reason, String details, double value) {}

    public static BacktestMetrics empty() {
        return new BacktestMetrics(Collections.emptyList(), Collections.emptyList(), Collections.emptyList(), 
                Collections.emptyList(), Collections.emptyList(), Collections.emptyList());
    }

    public BacktestMetrics(List<Long> timestamps, List<Float> values, List<Float> benchmarkValues, 
                           List<RotationEvent> rebalanceEvents, List<Map<String, Double>> distribution,
                           List<Map<String, Double>> strategyHistory) {
        this.timestamps = timestamps;
        this.values = values;
        this.benchmarkValues = benchmarkValues;
        this.rebalanceEvents = rebalanceEvents;
        this.distribution = distribution;
        this.strategyHistory = strategyHistory;
        
        if (values.isEmpty()) {
            this.startValue = 0;
            this.endValue = 0;
            this.totalReturn = 0;
            this.cagr = 0;
            this.volatility = 0;
            this.drawdown = 0;
            this.sharpeRatio = 0;
            this.recoveryRatio = 0;
            return;
        }

        this.startValue = values.get(0);
        this.endValue = values.get(values.size() - 1);

        double calculatedTotalReturn = FinanceCalculator.calculateTotalReturn(values);
        double calculatedCAGR = FinanceCalculator.calculateCAGR(values);
        double calculatedVolatility = FinanceCalculator.calculateAnnualizedVolatility(values);
        double calculatedDrawdown = FinanceCalculator.calculateMaxDrawdown(values);
        double calculatedSharpeRatio = FinanceCalculator.calculateSharpeRatio(calculatedCAGR, 0.02, calculatedVolatility);
        double calculatedRecoveryRatio = FinanceCalculator.calculateRecoveryRatio(calculatedTotalReturn * 100, calculatedDrawdown * 100);

        this.totalReturn = (float) (calculatedTotalReturn * 100);
        this.cagr = (float) (calculatedCAGR * 100);
        this.volatility = (float) (calculatedVolatility * 100);
        this.drawdown = (float) (calculatedDrawdown * 100);
        this.sharpeRatio = (float) calculatedSharpeRatio;
        this.recoveryRatio = (float) calculatedRecoveryRatio;
    }

    public List<Long> getTimestamps() { return timestamps; }
    public List<Float> getValues() { return values; }
    public List<Float> getBenchmarkValues() { return benchmarkValues; }
    public List<RotationEvent> getRebalanceEvents() { return rebalanceEvents; }
    public List<Map<String, Double>> getDistribution() { return distribution; }
    public List<Map<String, Double>> getStrategyHistory() { return strategyHistory; }
    public float getStartValue() { return startValue; }
    public float getEndValue() { return endValue; }
    public float getCagr() { return cagr; }
    public float getVolatility() { return volatility; }
    public float getDrawdown() { return drawdown; }
    public float getSharpeRatio() { return sharpeRatio; }
    public float getRecoveryRatio() { return recoveryRatio; }
    public float getTotalReturn() { return totalReturn; }
}
