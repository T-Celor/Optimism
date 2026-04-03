package com.optimism.backtest.domain.model;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

public class BacktestStrategy {
    private final float initialCapital;
    private final boolean accumulating;
    private final List<StrategyStep> steps;
    private final RebalanceFrequency rebalanceFrequency;
    private final Float rebalanceThreshold;
    private final boolean isRelativeThreshold;
    private final TreeMap<LocalDate, StrategyStep> sortedStepsCache = new TreeMap<>();

    public enum RebalanceFrequency { NONE, MONTHLY, QUARTERLY, YEARLY }

    public BacktestStrategy(float initialCapital, boolean accumulating, List<StrategyStep> steps, 
                            RebalanceFrequency rebalanceFrequency, Float rebalanceThreshold, boolean isRelativeThreshold) {
        this.initialCapital = initialCapital;
        this.accumulating = accumulating;
        this.steps = new ArrayList<>(steps);
        this.steps.sort(Comparator.comparing(StrategyStep::startDate));
        this.rebalanceFrequency = rebalanceFrequency != null ? rebalanceFrequency : RebalanceFrequency.NONE;
        this.rebalanceThreshold = rebalanceThreshold;
        this.isRelativeThreshold = isRelativeThreshold;
        
        for (StrategyStep step : this.steps) {
            this.sortedStepsCache.put(step.startDate(), step);
        }
        
        validateWeights();
    }

    private void validateWeights() {
        for (StrategyStep step : steps) {
            double sum = step.assets().stream().mapToDouble(AssetAllocation::weight).sum();
            if (sum > 1.001) {
                throw new IllegalArgumentException("Total wallet weight in step starting " + step.startDate() + " cannot exceed 100% (currently " + (sum * 100) + "%)");
            }
        }
    }

    public Set<String> getAllTickers() {
        return steps.stream()
                .flatMap(step -> step.assets().stream().map(AssetAllocation::ticker))
                .collect(Collectors.toSet());
    }

    public LocalDate getStartDate() {
        return steps.stream()
                .map(StrategyStep::startDate)
                .min(LocalDate::compareTo)
                .orElse(null);
    }

    public float getInitialCapital() { return initialCapital; }
    public boolean isAccumulating() { return accumulating; }
    public List<StrategyStep> getSteps() { return steps; }
    public RebalanceFrequency getRebalanceFrequency() { return rebalanceFrequency; }
    public Float getRebalanceThreshold() { return rebalanceThreshold; }
    public boolean isRelativeThreshold() { return isRelativeThreshold; }

    public StrategyStep getStepForDate(LocalDate date) {
        if (sortedStepsCache.isEmpty()) return null;
        Map.Entry<LocalDate, StrategyStep> entry = sortedStepsCache.floorEntry(date);
        return entry != null ? entry.getValue() : sortedStepsCache.firstEntry().getValue();
    }

    public record StrategyStep(LocalDate startDate, List<AssetAllocation> assets) {}
    public record AssetAllocation(String ticker, double weight, double leverage) {}
}
