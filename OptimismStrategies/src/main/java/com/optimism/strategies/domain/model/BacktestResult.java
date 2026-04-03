package com.optimism.strategies.domain.model;

import java.time.LocalDate;
import java.util.List;

public record BacktestResult(
    LocalDate latestDate,
    String action,
    String explanation,
    String color,
    List<Long> simulationTimestamps,
    List<Float> simulationValues,
    List<Float> benchmarkValues,
    List<RotationEvent> rotations,
    float cagr,
    float volatility,
    float maxDrawdown,
    float sharpeRatio,
    float totalReturn
) {
    public record RotationEvent(String date, String fromAsset, String toAsset, double valueAtSwitch) {}
}
