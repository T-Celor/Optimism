package com.optimism.strategies.infrastructure.rest;

import com.optimism.strategies.domain.model.BacktestResponseDTO;
import com.optimism.strategies.domain.service.YieldStrategyService;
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

@Path("/api/strategies/threeyield")
@ApplicationScoped
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ThreeyieldResource {

    @Inject
    YieldStrategyService yieldService;

    @GET
    @Blocking
    public Uni<BacktestResponseDTO> get(@QueryParam("leverage") Float leverage) {
        return yieldService.calculateCached(leverage != null ? leverage : 1.0f);
    }
}
