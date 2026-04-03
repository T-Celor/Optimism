package com.optimism.backtest.domain.model;

import java.util.List;

public record MonteCarloSimulation(
    int simulations,
    int horizonDays,
    List<Double> finalValues,
    List<Double> cagrs,
    List<Double> drawdowns,
    double p5Value,
    double p50Value,
    double p95Value,
    double p5Cagr,
    double p50Cagr,
    double p95Cagr,
    double p5Drawdown,
    double p50Drawdown,
    double p95Drawdown,
    double meanCagr,
    double meanDrawdown
) {}
