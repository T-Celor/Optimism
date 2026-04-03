package com.optimism.strategies.domain.model;

import java.time.LocalDate;
import java.util.Map;

public record YieldHistoryPoint(LocalDate date, Map<String, Double> seriesValues) {}
