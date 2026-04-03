package com.optimism.strategies.domain.port;

import java.time.LocalDate;
import java.util.TreeMap;

public interface EconomicDataSource {
    TreeMap<LocalDate, Double> getSeriesData(String seriesId);
}
