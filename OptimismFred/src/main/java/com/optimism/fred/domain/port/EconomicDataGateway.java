package com.optimism.fred.domain.port;

import java.time.LocalDate;
import java.util.TreeMap;

public interface EconomicDataGateway {
    TreeMap<LocalDate, Double> getSeriesData(String seriesId);
}
