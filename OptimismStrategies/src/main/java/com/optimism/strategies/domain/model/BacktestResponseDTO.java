package com.optimism.strategies.domain.model;

import com.optimism.backtest.domain.model.BacktestMetrics;
import com.optimism.backtest.domain.model.MonteCarloSimulation;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public record BacktestResponseDTO(
    String date,
    StrategyDescriptionDTO strategy,
    List<Long> timestamps,
    List<Float> values,
    List<Float> benchmarkValues,
    List<RotationEventDTO> rotations,
    List<Map<String, Double>> distribution,
    List<Map<String, Double>> macroHistory,
    MonteCarloDTO monteCarlo,
    float cagr,
    float drawdown,
    float sharpeRatio,
    float totalReturn
) {
    public record StrategyDescriptionDTO(
        String name,
        String subtitle,
        String goals,
        String pros,
        String cons,
        String currentStatus,
        String action
    ) {}

    public record RotationEventDTO(String date, String reason, String details, double value) {}

    public record MonteCarloDTO(
        List<Float> finalValues,
        List<Float> cagrs,
        List<Float> drawdowns,
        float p5Value, float p50Value, float p95Value,
        float p5Cagr, float p50Cagr, float p95Cagr,
        float p5Drawdown, float p50Drawdown, float p95Drawdown,
        float meanCagr, float meanDrawdown
    ) {
        public static MonteCarloDTO from(MonteCarloSimulation res) {
            if (res == null) return null;
            return new MonteCarloDTO(
                res.finalValues().stream().map(Double::floatValue).collect(Collectors.toList()),
                res.cagrs().stream().map(Double::floatValue).collect(Collectors.toList()),
                res.drawdowns().stream().map(Double::floatValue).collect(Collectors.toList()),
                (float)res.p5Value(), (float)res.p50Value(), (float)res.p95Value(),
                (float)res.p5Cagr(), (float)res.p50Cagr(), (float)res.p95Cagr(),
                (float)res.p5Drawdown(), (float)res.p50Drawdown(), (float)res.p95Drawdown(),
                (float)res.meanCagr(), (float)res.meanDrawdown()
            );
        }
    }

    public static BacktestResponseDTO empty() {
        return new BacktestResponseDTO("", null, Collections.emptyList(), Collections.emptyList(), Collections.emptyList(), 
            Collections.emptyList(), Collections.emptyList(), Collections.emptyList(), null, 0, 0, 0, 0);
    }

    public static BacktestResponseDTO from(BacktestMetrics metrics, StrategyDescriptionDTO strategy, List<Map<String, Double>> macroHistory, MonteCarloSimulation mc) {
        List<RotationEventDTO> rotationDTOs = metrics.getRebalanceEvents().stream()
            .map(rot -> new RotationEventDTO(
                java.time.LocalDate.ofEpochDay(rot.timestamp() / 86400).toString(),
                rot.reason(), rot.details(), rot.value()
            )).toList();

        return new BacktestResponseDTO(
            metrics.getTimestamps().isEmpty() ? "" : java.time.LocalDate.ofEpochDay(metrics.getTimestamps().get(metrics.getTimestamps().size()-1)/86400).toString(),
            strategy,
            metrics.getTimestamps(), metrics.getValues(), metrics.getBenchmarkValues(),
            rotationDTOs, metrics.getDistribution(), macroHistory,
            MonteCarloDTO.from(mc),
            metrics.getCagr(), metrics.getDrawdown(), metrics.getSharpeRatio(), metrics.getTotalReturn()
        );
    }
}
