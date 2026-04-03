package com.optimism.backtest.domain.model;

import java.time.LocalDate;
import java.util.*;

public class BacktestParams {
    public float initialCapital;
    public boolean accumulating;
    public String benchmarkTicker = "VTISIM";
    public List<AllocationStep> steps = new ArrayList<>();
    
    // Rebalancing settings
    public BacktestStrategy.RebalanceFrequency rebalanceFrequency = BacktestStrategy.RebalanceFrequency.NONE;
    public Float rebalanceThreshold;
    public boolean isRelativeThreshold;

    public record AllocationStep(LocalDate startDate, List<BacktestStrategy.AssetAllocation> assets) {}

    public List<BacktestStrategy.AssetAllocation> getAssetsForDate(LocalDate date) {
        if (steps.isEmpty()) return Collections.emptyList();
        TreeMap<LocalDate, List<BacktestStrategy.AssetAllocation>> sortedSteps = new TreeMap<>();
        for (AllocationStep step : steps) {
            sortedSteps.put(step.startDate(), step.assets());
        }
        Map.Entry<LocalDate, List<BacktestStrategy.AssetAllocation>> entry = sortedSteps.floorEntry(date);
        return entry != null ? entry.getValue() : sortedSteps.firstEntry().getValue();
    }
}
