package com.optimism.fred.domain.port;

public interface SeriesFetcher {
    String fetchSeriesCsv(String seriesId);
}
