package com.optimism.yahoo.domain.service;

import com.optimism.yahoo.domain.model.StockData;
import com.optimism.yahoo.domain.model.StockMetrics;
import com.optimism.yahoo.domain.port.StockDataSource;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.List;

@ApplicationScoped
public class StockService {

    @Inject
    StockDataSource dataSource;

    public Uni<StockMetrics> getStockMetrics(String ticker, boolean accumulating) {
        return dataSource.getStockData(ticker, accumulating)
                .map(this::calculateMetrics);
    }

    public Uni<List<StockMetrics>> getMultipleStockMetrics(List<String> tickers, boolean accumulating) {
        return Multi.createFrom().iterable(tickers)
                .onItem().transformToUni(ticker -> getStockMetrics(ticker, accumulating)
                        .onFailure().recoverWithItem(() -> null))
                .merge()
                .filter(item -> item != null)
                .collect().asList()
                .map(this::normalizeTimestamps);
    }

    private StockMetrics calculateMetrics(StockData data) {
        List<Float> values = data.getValues();
        if (values == null || values.isEmpty()) return null;

        float startValue = values.get(0);
        float endValue = values.get(values.size() - 1);

        // Professional precision using Double, then casting to Float for the model
        double cagr = FinanceCalculator.calculateCAGR(values);
        double volatility = FinanceCalculator.calculateAnnualizedVolatility(values);
        double drawdown = FinanceCalculator.calculateMaxDrawdown(values);
        double totalReturn = FinanceCalculator.calculateTotalReturn(values);
        
        double sharpeRatio = FinanceCalculator.calculateSharpeRatio(cagr, 0.0, volatility);
        double recoveryRatio = FinanceCalculator.calculateRecoveryRatio(totalReturn * 100, drawdown * 100);

        return new StockMetrics(
                data.getTicker(),
                data.getName(),
                startValue,
                endValue,
                (float) (cagr * 100),
                (float) (volatility * 100),
                (float) (drawdown * 100),
                (float) sharpeRatio,
                (float) recoveryRatio,
                data.getDividend(),
                data.getPe(),
                data.getRoe(),
                data.getTimestamps(),
                values
        );
    }

    private List<StockMetrics> normalizeTimestamps(List<StockMetrics> list) {
        if (list.isEmpty()) return list;

        int minSize = list.stream()
                .mapToInt(m -> m.getTimestamps().size())
                .min()
                .orElse(0);

        return list.stream().map(m -> {
            if (m.getTimestamps().size() > minSize) {
                int diff = m.getTimestamps().size() - minSize;
                return new StockMetrics(
                        m.getTicker(), m.getName(), m.getStartValue(), m.getEndValue(), m.getCagr(),
                        m.getVolatility(), m.getDrawdown(), m.getSharpeRatio(), m.getRecoveryRatio(),
                        m.getDividend(), m.getPe(), m.getRoe(),
                        m.getTimestamps().subList(diff, m.getTimestamps().size()),
                        m.getValues().subList(diff, m.getValues().size())
                );
            }
            return m;
        }).toList();
    }
}
