package com.optimism.backtest.domain.model;

import java.util.List;

public record HistoricalPriceData(String ticker, List<Long> timestamps, List<Float> values) {}
