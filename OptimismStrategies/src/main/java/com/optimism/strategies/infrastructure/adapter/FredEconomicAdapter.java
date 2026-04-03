package com.optimism.strategies.infrastructure.adapter;

import com.optimism.fred.FredDataService;
import com.optimism.strategies.domain.port.EconomicDataSource;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.time.LocalDate;
import java.util.TreeMap;

@ApplicationScoped
public class FredEconomicAdapter implements EconomicDataSource {

    @Inject
    FredDataService fredDataService;

    @Override
    public TreeMap<LocalDate, Double> getSeriesData(String seriesId) {
        return fredDataService.getSeriesData(seriesId);
    }
}
