package com.optimism.yahoo.infrastructure.adapter.yahoo;

import com.optimism.yahoo.infrastructure.adapter.yahoo.dto.YahooQuoteSummaryResponse;
import io.smallrye.mutiny.Uni;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Response; // Import Response
import org.eclipse.microprofile.rest.client.annotation.ClientHeaderParam;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

@RegisterRestClient(configKey = "yahoo-finance")
public interface YahooFinanceClient {

    @GET
    @Path("/v8/finance/chart/{symbol}")
    @ClientHeaderParam(name = "User-Agent", value = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
    @ClientHeaderParam(name = "Accept", value = "application/json")
    @ClientHeaderParam(name = "Content-Type", value = "application/json")
    Uni<YahooFinanceResponse> getChart(
            @PathParam("symbol") String symbol,
            @QueryParam("interval") String interval,
            @QueryParam("region") String region,
            @QueryParam("period1") Long period1,
            @QueryParam("period2") Long period2,
            @QueryParam("crumb") String crumb,
            @HeaderParam("Cookie") String cookie);

    @GET
    @Path("/v7/finance/options/{symbol}")
    @ClientHeaderParam(name = "User-Agent", value = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
    @ClientHeaderParam(name = "Accept", value = "application/json")
    @ClientHeaderParam(name = "Content-Type", value = "application/json")
    Uni<YahooFinanceRatioResponse> getRatio(
            @PathParam("symbol") String symbol,
            @QueryParam("crumb") String crumb,
            @HeaderParam("Cookie") String cookie);

    @GET
    @Path("/v10/finance/quoteSummary/{symbol}")
    @ClientHeaderParam(
            name = "User-Agent",
            value = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/108.0.0.0 Safari/537.36"
    )
    @ClientHeaderParam(name = "Accept", value = "application/json")
    @ClientHeaderParam(name = "Content-Type", value = "application/json")
    Uni<YahooQuoteSummaryResponse> getQuoteSummary(
            @PathParam("symbol") String symbol,
            @QueryParam("modules") String modules,
            @QueryParam("crumb") String crumb,
            @HeaderParam("Cookie") String cookie
    );

    @GET
    @Path("/v10/finance/quoteSummary/{symbol}")
    @ClientHeaderParam(
            name = "User-Agent",
            value = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/108.0.0.0 Safari/537.36"
    )
    // Removed Accept and Content-Type headers for this debugging method
    Uni<Response> getQuoteSummaryAsString( // Changed return type to Uni<Response>
            @PathParam("symbol") String symbol,
            @QueryParam("modules") String modules,
            @QueryParam("crumb") String crumb,
            @HeaderParam("Cookie") String cookie
    );
}
