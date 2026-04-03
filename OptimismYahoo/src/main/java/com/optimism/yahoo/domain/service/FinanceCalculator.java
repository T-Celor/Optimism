package com.optimism.yahoo.domain.service;

import java.util.ArrayList;
import java.util.List;

public class FinanceCalculator {

    /**
     * Calculates the Compound Annual Growth Rate (CAGR) based on daily data.
     * Formula: (End / Start)^(1 / Years) - 1
     */
    public static double calculateCAGR(List<Float> values) {
        if (values == null || values.size() < 2) return 0.0;
        double start = values.get(0);
        double end = values.get(values.size() - 1);
        if (start <= 0 || end <= 0) return 0.0;
        
        // Trading days in a year is approx 252
        double years = values.size() / 252.0;
        if (years < (1.0/252.0)) return 0.0;
        
        return Math.pow(end / start, 1.0 / years) - 1.0;
    }

    /**
     * Calculates Daily Returns to be used for Volatility and Sharpe.
     */
    public static List<Double> calculateDailyReturns(List<Float> values) {
        List<Double> returns = new ArrayList<>();
        for (int i = 1; i < values.size(); i++) {
            double prev = values.get(i - 1);
            if (prev > 0) {
                returns.add((double) (values.get(i) / prev) - 1.0);
            } else {
                returns.add(0.0);
            }
        }
        return returns;
    }

    /**
     * Annualized Volatility based on standard deviation of daily returns.
     */
    public static double calculateAnnualizedVolatility(List<Float> values) {
        List<Double> dailyReturns = calculateDailyReturns(values);
        if (dailyReturns.size() < 2) return 0.0;

        double mean = dailyReturns.stream().mapToDouble(d -> d).average().orElse(0.0);
        double sumSqDiff = 0;
        for (double r : dailyReturns) {
            sumSqDiff += Math.pow(r - mean, 2);
        }
        double dailyStdDev = Math.sqrt(sumSqDiff / (dailyReturns.size() - 1));
        
        // Annualize daily volatility (sqrt of 252 trading days)
        return dailyStdDev * Math.sqrt(252);
    }

    public static double calculateMaxDrawdown(List<Float> values) {
        if (values == null || values.size() < 2) return 0.0;
        double maxDrawdown = 0.0;
        double peak = values.get(0);
        for (float value : values) {
            if (value > peak) peak = value;
            double drawdown = (peak - value) / peak;
            if (drawdown > maxDrawdown) maxDrawdown = drawdown;
        }
        return maxDrawdown;
    }

    public static double calculateSharpeRatio(double annualizedReturn, double riskFreeRate, double annualizedVolatility) {
        if (annualizedVolatility <= 0) return 0.0;
        return (annualizedReturn - riskFreeRate) / annualizedVolatility;
    }

    /**
     * Recovery Ratio: Total Return / Max Drawdown
     * Common metric to see if the return was worth the pain.
     */
    public static double calculateRecoveryRatio(double totalReturnPercent, double maxDrawdownPercent) {
        if (maxDrawdownPercent <= 0) return 0.0;
        return totalReturnPercent / maxDrawdownPercent;
    }

    public static double calculateTotalReturn(List<Float> values) {
        if (values == null || values.size() < 2) return 0.0;
        double start = values.get(0);
        double end = values.get(values.size() - 1);
        if (start <= 0) return 0.0;
        return (end - start) / start;
    }
}
