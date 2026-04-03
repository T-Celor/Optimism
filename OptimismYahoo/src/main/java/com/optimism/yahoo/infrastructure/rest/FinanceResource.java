package com.optimism.yahoo.infrastructure.rest;

import com.optimism.yahoo.domain.model.StockMetrics;
import com.optimism.yahoo.domain.service.StockService;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.QueryParam;
import org.jboss.resteasy.reactive.RestResponse;

import java.util.List;
import java.util.stream.Stream;

@Path("/finance/ticker")
@ApplicationScoped
public class FinanceResource {

    @Inject
    StockService stockService;

    @GET
    @Path("/single")
    public Uni<RestResponse<StockMetrics>> getStockData(
            @QueryParam("ticker") String ticker,
            @QueryParam("accumulating") Boolean accumulating) {

        return stockService.getStockMetrics(ticker, accumulating != null && accumulating)
                .map(RestResponse::ok)
                .onFailure().recoverWithItem(f -> RestResponse.status(500));
    }

    @GET
    @Path("/multiple")
    public Uni<RestResponse<List<StockMetrics>>> getStocksData(
            @QueryParam("tickers") String tickers,
            @QueryParam("accumulating") Boolean accumulating) {

        List<String> tickerList = Stream.of(tickers.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();

        return stockService.getMultipleStockMetrics(tickerList, accumulating != null && accumulating)
                .map(RestResponse::ok)
                .onFailure().recoverWithItem(f -> RestResponse.status(500));
    }
}
