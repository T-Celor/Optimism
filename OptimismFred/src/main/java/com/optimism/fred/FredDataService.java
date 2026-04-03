package com.optimism.fred;

import com.optimism.fred.domain.port.EconomicDataGateway;
import com.optimism.fred.domain.service.FredSeriesService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.time.LocalDate;
import java.util.TreeMap;

@ApplicationScoped
public class FredDataService implements EconomicDataGateway {

    @Inject
    FredSeriesService seriesService;

    @Override
    public TreeMap<LocalDate, Double> getSeriesData(String seriesId) {
        return seriesService.getSeriesData(seriesId);
    }
}
