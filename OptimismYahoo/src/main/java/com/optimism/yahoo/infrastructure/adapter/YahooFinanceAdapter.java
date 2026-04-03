package com.optimism.yahoo.infrastructure.adapter;

import com.optimism.yahoo.infrastructure.adapter.yahoo.YahooAuthService;
import com.optimism.yahoo.infrastructure.adapter.yahoo.YahooFinanceClient;
import com.optimism.yahoo.infrastructure.adapter.yahoo.YahooFinanceResponse;
import com.optimism.yahoo.infrastructure.adapter.yahoo.YahooFinanceRatioResponse;
import com.optimism.yahoo.domain.model.StockData;
import com.optimism.yahoo.domain.port.StockDataSource;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@ApplicationScoped
public class YahooFinanceAdapter {

    private static final Logger LOG = LoggerFactory.getLogger(YahooFinanceAdapter.class);
    
    private static final Map<String, StockData> CACHE = new ConcurrentHashMap<>();
    private static final long CACHE_TTL_MS = 24 * 3600_000;
    private static final Map<String, Long> CACHE_TIMESTAMPS = new ConcurrentHashMap<>();

    @Inject
    @RestClient
    YahooFinanceClient client;

    @Inject
    YahooAuthService authService;

    public Uni<StockData> getStockData(String ticker, boolean accumulating, LocalDate startDate, LocalDate endDate) {
        String cacheKey = ticker + "_" + accumulating + "_" + startDate + "_" + endDate;
        
        if (CACHE.containsKey(cacheKey) && (System.currentTimeMillis() - CACHE_TIMESTAMPS.get(cacheKey) < CACHE_TTL_MS)) {
            return Uni.createFrom().item(CACHE.get(cacheKey));
        }

        return fetchWithRetry(ticker, accumulating, startDate, endDate, 0)
                .onItem().transform(data -> {
                    if (data != null) {
                        CACHE.put(cacheKey, data);
                        CACHE_TIMESTAMPS.put(cacheKey, System.currentTimeMillis());
                    }
                    return data;
                });
    }

    private Uni<StockData> fetchWithRetry(String ticker, boolean accumulating, LocalDate startDate, LocalDate endDate, int attempt) {
        String crumb = authService.getCrumb();
        String cookie = authService.getCookie();
        long period1 = startDate.atStartOfDay(ZoneOffset.UTC).toEpochSecond();
        long period2 = endDate.atStartOfDay(ZoneOffset.UTC).toEpochSecond();

        return Uni.combine().all().unis(
            client.getChart(ticker, "1d", "US", period1, period2, crumb, cookie)
                .ifNoItem().after(Duration.ofSeconds(15)).failWith(() -> new RuntimeException("Yahoo chart timeout: " + ticker)),
            client.getRatio(ticker, crumb, cookie)
                .onFailure().recoverWithItem(new YahooFinanceRatioResponse())
        ).asTuple().map(results -> {
            YahooFinanceResponse chart = (YahooFinanceResponse) results.getItem1();
            YahooFinanceRatioResponse ratio = (YahooFinanceRatioResponse) results.getItem2();
            return convertToStockData(chart, ticker, accumulating, ratio);
        })
        .onFailure(this::isUnauthorized).recoverWithUni(f -> {
            if (attempt < 1) {
                authService.refreshAuth();
                return fetchWithRetry(ticker, accumulating, startDate, endDate, attempt + 1);
            }
            return Uni.createFrom().failure(f);
        });
    }

    private boolean isUnauthorized(Throwable t) {
        String msg = t.getMessage() != null ? t.getMessage().toLowerCase() : "";
        return msg.contains("401") || msg.contains("unauthorized") || msg.contains("cookie") || msg.contains("crumb");
    }

    private StockData convertToStockData(YahooFinanceResponse chartResponse, String ticker, boolean accumulating, YahooFinanceRatioResponse ratioResponse) {
        if (chartResponse == null || chartResponse.chart == null || chartResponse.chart.result == null || chartResponse.chart.result.isEmpty()) {
            return null;
        }
        var result = chartResponse.chart.result.get(0);
        if (result.timestamp == null || result.indicators == null) return null;

        List<Float> originalValues = null;
        if (accumulating && result.indicators.adjclose != null && !result.indicators.adjclose.isEmpty()) {
            originalValues = result.indicators.adjclose.get(0).adjclose;
        }
        if (originalValues == null && result.indicators.quote != null && !result.indicators.quote.isEmpty()) {
            originalValues = result.indicators.quote.get(0).close;
        }
        if (originalValues == null) return null;
        
        List<Float> values = new ArrayList<>(originalValues);
        for (int i = 0; i < values.size(); i++) {
            if (values.get(i) == null) {
                if (i == 0) {
                    int j = i + 1;
                    while (j < values.size() && values.get(j) == null) j++;
                    values.set(i, j < values.size() ? values.get(j) : 0.0f);
                } else values.set(i, values.get(i - 1));
            }
        }

        String name = ticker;
        float dividend = 0.0f, pe = 0.0f, roe = 0.0f;
        if (ratioResponse != null && ratioResponse.optionChain != null && ratioResponse.optionChain.result != null && !ratioResponse.optionChain.result.isEmpty()) {
            var quote = ratioResponse.optionChain.result.get(0).quote;
            if (quote != null) {
                name = quote.longName;
                if (quote.epsCurrentYear != 0) pe = quote.regularMarketPrice / quote.epsCurrentYear;
                dividend = quote.trailingAnnualDividendYield * 100;
                if (quote.bookValue != 0) roe = (quote.epsCurrentYear / quote.bookValue) * 100;
            }
        }
        return new StockData(ticker, name, result.timestamp, values, dividend, pe, roe);
    }
}
