package com.optimism.backtest.domain.service;

import com.optimism.backtest.domain.model.BacktestMetrics;
import com.optimism.backtest.domain.model.BacktestStrategy;
import com.optimism.backtest.domain.model.HistoricalPriceData;
import jakarta.enterprise.context.ApplicationScoped;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@ApplicationScoped
public class BacktestSimulator {

    private static final double TRANSACTION_FEE_RATE = 0.01;
    private static final long SECONDS_IN_DAY = 86400;

    public BacktestMetrics run(BacktestStrategy strategy, Map<String, HistoricalPriceData> priceData, HistoricalPriceData benchmark) {
        return run(strategy, priceData, benchmark, null, null);
    }

    public BacktestMetrics run(BacktestStrategy strategy, Map<String, HistoricalPriceData> priceData, HistoricalPriceData benchmark, LocalDate requestedStart, LocalDate requestedEnd) {
        if (strategy.getSteps().isEmpty() || priceData.isEmpty()) {
            return BacktestMetrics.empty();
        }

        SyncedData synced = refactorData(strategy, priceData, benchmark, requestedStart, requestedEnd);
        if (synced == null) return BacktestMetrics.empty();

        double initialCapital = strategy.getInitialCapital();
        SimulationState state = new SimulationState(initialCapital);
        Set<String> allTickers = strategy.getAllTickers();
        BacktestResults results = new BacktestResults(synced.timestamps.size(), initialCapital, allTickers);

        float benchmarkBasePrice = 0;
        if (synced.benchmarkMap != null && !synced.timestamps.isEmpty()) {
            benchmarkBasePrice = getPriceAtOrBefore(synced.benchmark, synced.benchmarkMap, synced.timestamps.getFirst());
        }

        for (int i = 0; i < synced.timestamps.size(); i++) {
            long ts = synced.timestamps.get(i);
            LocalDate date = LocalDate.ofEpochDay(Math.floorDiv(ts, SECONDS_IN_DAY));
            BacktestStrategy.StrategyStep step = strategy.getStepForDate(date);

            RebalanceTrigger trigger = checkRebalanceTrigger(state, step, strategy, date);
            if (trigger != null) {
                rebalance(state, step, strategy, ts, results, trigger);
            }

            if (i > 0) {
                updatePortfolioValue(state, step, strategy, synced.priceMaps, synced.timestamps, i);
            }

            recordDailySnapshot(state, ts, results, synced.benchmarkMap, benchmarkBasePrice);
        }

        return results.toMetrics();
    }

    private float getPriceAtOrBefore(HistoricalPriceData data, Map<Long, Float> dataMap, long timestamp) {
        Float price = dataMap.get(timestamp);
        if (price != null) return price;
        
        float lastPrice = 0;
        for (int i = 0; i < data.timestamps().size(); i++) {
            if (data.timestamps().get(i) <= timestamp) {
                lastPrice = data.values().get(i);
            } else {
                break;
            }
        }
        if (lastPrice == 0 && !data.values().isEmpty()) return data.values().getFirst();
        return lastPrice;
    }

    private record SyncedData(List<Long> timestamps, Map<String, Map<Long, Float>> priceMaps, HistoricalPriceData benchmark, Map<Long, Float> benchmarkMap) {}

    private SyncedData refactorData(BacktestStrategy strategy, Map<String, HistoricalPriceData> priceData, HistoricalPriceData benchmark, LocalDate requestedStart, LocalDate requestedEnd) {
        Long startTimeStamp = findGlobalStartTimeStamp(strategy, priceData, benchmark, requestedStart);
        Long endTimeStamp = findEndTimeStamp(priceData, benchmark, requestedEnd);
        
        if (startTimeStamp > endTimeStamp) return null;

        TreeSet<Long> masterTimestamps = new TreeSet<>();
        priceData.values().forEach(data -> masterTimestamps.addAll(data.timestamps()));
        if (benchmark != null) masterTimestamps.addAll(benchmark.timestamps());

        List<Long> syncedTimestamps = masterTimestamps.stream()
                .filter(ts -> ts >= startTimeStamp && ts <= endTimeStamp)
                .collect(Collectors.toList());

        if (syncedTimestamps.isEmpty()) return null;

        Map<String, Map<Long, Float>> priceMaps = new HashMap<>();
        priceData.forEach((ticker, data) -> {
            Map<Long, Float> tickerMap = new HashMap<>();
            for (int i = 0; i < data.timestamps().size(); i++) {
                tickerMap.put(data.timestamps().get(i), data.values().get(i));
            }
            priceMaps.put(ticker, tickerMap);
        });

        Map<Long, Float> benchmarkMap = null;
        if (benchmark != null) {
            benchmarkMap = new HashMap<>();
            for (int i = 0; i < benchmark.timestamps().size(); i++) {
                benchmarkMap.put(benchmark.timestamps().get(i), benchmark.values().get(i));
            }
        }

        return new SyncedData(syncedTimestamps, priceMaps, benchmark, benchmarkMap);
    }

    private Long findEndTimeStamp(Map<String, HistoricalPriceData> priceData, HistoricalPriceData benchmark, LocalDate requestedEnd) {
        Long end = requestedEnd != null ? requestedEnd.getLong(java.time.temporal.ChronoField.EPOCH_DAY) * SECONDS_IN_DAY : Long.MAX_VALUE;
        if (benchmark != null && !benchmark.timestamps().isEmpty()) end = Math.min(end, benchmark.timestamps().getLast());
        return end;
    }

    private Long findGlobalStartTimeStamp(BacktestStrategy strategy, Map<String, HistoricalPriceData> priceData, HistoricalPriceData benchmark, LocalDate requestedStart) {
        LocalDate strategyStart = strategy.getStartDate();
        Long startLimit = (requestedStart != null && requestedStart.isAfter(strategyStart) ? requestedStart : strategyStart).getLong(java.time.temporal.ChronoField.EPOCH_DAY) * SECONDS_IN_DAY;

        long earliestInAssets = (benchmark != null && !benchmark.timestamps().isEmpty()) ? benchmark.timestamps().getFirst() : 0;
        for (HistoricalPriceData data : priceData.values()) {
            if (!data.timestamps().isEmpty()) earliestInAssets = Math.max(earliestInAssets, data.timestamps().getFirst());
        }
        
        return Math.max(startLimit, earliestInAssets);
    }

    private RebalanceTrigger checkRebalanceTrigger(SimulationState state, BacktestStrategy.StrategyStep step, BacktestStrategy strategy, LocalDate date) {
        if (!state.isStarted()) return new RebalanceTrigger("Initial", "Strategy Start");
        if (!step.equals(state.currentStep)) return new RebalanceTrigger("Rotation", "New Strategy Step");
        
        if (strategy.getRebalanceFrequency() != BacktestStrategy.RebalanceFrequency.NONE && state.lastRebalance != null) {
            boolean freqTriggered = switch (strategy.getRebalanceFrequency()) {
                case MONTHLY -> date.getMonth() != state.lastRebalance.getMonth();
                case QUARTERLY -> (date.getMonthValue() - 1) / 3 != (state.lastRebalance.getMonthValue() - 1) / 3;
                case YEARLY -> date.getYear() != state.lastRebalance.getYear();
                default -> false;
            };
            if (freqTriggered) return new RebalanceTrigger("Calendar", strategy.getRebalanceFrequency().name());
        }

        if (strategy.getRebalanceThreshold() != null && state.portfolioValue > 0) {
            for (BacktestStrategy.AssetAllocation asset : step.assets()) {
                double target = asset.weight();
                double actual = state.assetHoldings.getOrDefault(asset.ticker(), 0.0) / state.portfolioValue;
                double drift = strategy.isRelativeThreshold() ? 
                    (target > 0 ? Math.abs(actual - target) / target : actual) : 
                    Math.abs(actual - target);
                
                if (drift > strategy.getRebalanceThreshold()) {
                    return new RebalanceTrigger("Threshold", asset.ticker() + " drift " + Math.round(drift * 100) + "%");
                }
            }
        }
        return null;
    }

    private void rebalance(SimulationState state, BacktestStrategy.StrategyStep step, BacktestStrategy strategy, long ts, BacktestResults results, RebalanceTrigger trigger) {
        double turnoverVolume = 0;
        Map<String, Double> nextHoldings = new HashMap<>();
        double totalWeight = 0;

        for (BacktestStrategy.AssetAllocation asset : step.assets()) {
            double targetVal = state.portfolioValue * asset.weight();
            turnoverVolume += Math.abs(targetVal - state.assetHoldings.getOrDefault(asset.ticker(), 0.0));
            nextHoldings.put(asset.ticker(), targetVal);
            totalWeight += asset.weight();
        }

        double targetCash = state.portfolioValue * Math.max(0, 1.0 - totalWeight);
        turnoverVolume += Math.abs(targetCash - state.assetHoldings.getOrDefault("CASH", 0.0));
        if (targetCash > 0) nextHoldings.put("CASH", targetCash);

        if (state.isStarted() && !trigger.reason.equals("Initial")) {
            double cost = (turnoverVolume / 2.0) * TRANSACTION_FEE_RATE;
            state.portfolioValue -= cost;
            double scale = state.portfolioValue / (state.portfolioValue + cost);
            nextHoldings.replaceAll((k, v) -> v * scale);
            results.addEvent(ts, trigger.reason, trigger.detail, state.portfolioValue);
        }

        state.assetHoldings = nextHoldings;
        state.currentStep = step;
        state.lastRebalance = LocalDate.ofEpochDay(Math.floorDiv(ts, SECONDS_IN_DAY));
    }

    private void updatePortfolioValue(SimulationState state, BacktestStrategy.StrategyStep step, BacktestStrategy strategy, Map<String, Map<Long, Float>> priceMaps, List<Long> timestamps, int index) {
        double totalToday = 0;
        long currentTs = timestamps.get(index);
        long prevTs = timestamps.get(index - 1);

        for (Map.Entry<String, Double> entry : state.assetHoldings.entrySet()) {
            String ticker = entry.getKey();
            double currentValue = entry.getValue();
            if (ticker.equals("CASH")) { totalToday += currentValue; continue; }

            Map<Long, Float> tickerMap = priceMaps.get(ticker);
            if (tickerMap != null) {
                Float pT = tickerMap.get(currentTs);
                Float pY = tickerMap.get(prevTs);

                if (pT != null && pY != null && pY > 0) {
                    double assetReturn = (double)(pT / pY) - 1.0;
                    double leverage = step.assets().stream()
                            .filter(a -> a.ticker().equals(ticker)).findFirst()
                            .map(BacktestStrategy.AssetAllocation::leverage).orElse(1.0);
                    currentValue *= (1.0 + (assetReturn * leverage));
                }
            }
            state.assetHoldings.put(ticker, currentValue);
            totalToday += currentValue;
        }
        state.portfolioValue = totalToday;
    }

    private void recordDailySnapshot(SimulationState state, long ts, BacktestResults results, Map<Long, Float> benchmarkMap, float benchmarkBasePrice) {
        results.timestamps.add(ts);
        results.portfolioValues.add((float) state.portfolioValue);

        if (benchmarkMap != null && benchmarkBasePrice > 0) {
            Float bT = benchmarkMap.get(ts);
            if (bT != null) {
                results.benchmarkValues.add((float) (results.initialCapital * (bT / benchmarkBasePrice)));
            } else {
                float lastVal = results.benchmarkValues.isEmpty() ? (float)results.initialCapital : results.benchmarkValues.getLast();
                results.benchmarkValues.add(lastVal);
            }
        } else {
            results.benchmarkValues.add((float) results.initialCapital);
        }

        Map<String, Double> dist = new HashMap<>();
        results.allTickers.forEach(ticker -> dist.put(ticker, 0.0));
        state.assetHoldings.forEach((k, v) -> dist.put(k, state.portfolioValue > 0 ? v / state.portfolioValue : 0));
        results.distributions.add(dist);
    }

    private record RebalanceTrigger(String reason, String detail) {}

    private static class SimulationState {
        double portfolioValue;
        Map<String, Double> assetHoldings = new HashMap<>();
        LocalDate lastRebalance;
        BacktestStrategy.StrategyStep currentStep;
        SimulationState(double initialCapital) { this.portfolioValue = initialCapital; }
        boolean isStarted() { return currentStep != null; }
    }

    private static class BacktestResults {
        final double initialCapital;
        final List<Long> timestamps;
        final List<Float> portfolioValues;
        final List<Float> benchmarkValues;
        final List<BacktestMetrics.RotationEvent> events = new ArrayList<>();
        final List<Map<String, Double>> distributions;
        final Set<String> allTickers;

        BacktestResults(int capacity, double initialCapital, Set<String> allTickers) {
            this.initialCapital = initialCapital;
            this.timestamps = new ArrayList<>(capacity);
            this.portfolioValues = new ArrayList<>(capacity);
            this.benchmarkValues = new ArrayList<>(capacity);
            this.distributions = new ArrayList<>(capacity);
            this.allTickers = allTickers;
        }
        void addEvent(long ts, String reason, String detail, double val) {
            events.add(new BacktestMetrics.RotationEvent(ts, reason, detail, val));
        }
        BacktestMetrics toMetrics() {
            return new BacktestMetrics(timestamps, portfolioValues, benchmarkValues, events, distributions, Collections.emptyList());
        }
    }
}
