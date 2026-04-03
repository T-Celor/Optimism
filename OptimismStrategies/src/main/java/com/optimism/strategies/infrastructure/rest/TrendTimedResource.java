package com.optimism.strategies.infrastructure.rest;

import com.optimism.strategies.domain.model.BacktestResponseDTO;
import com.optimism.strategies.domain.service.TrendTimedStrategyService; // Changed import
import io.smallrye.common.annotation.Blocking;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

@Path("/api/strategies/trendtimed")
@ApplicationScoped
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class TrendTimedResource {

    @Inject
    TrendTimedStrategyService trendTimedStrategyService; // Changed injected service

    @GET
    @Blocking
    public Uni<BacktestResponseDTO> get(@QueryParam("leverage") Float leverage) {
        return trendTimedStrategyService.calculateCached(leverage != null ? leverage : 1.0f); // Changed method call
    }
}
