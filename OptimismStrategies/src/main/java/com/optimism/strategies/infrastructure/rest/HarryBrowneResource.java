package com.optimism.strategies.infrastructure.rest;

import com.optimism.strategies.domain.model.BacktestResponseDTO;
import com.optimism.strategies.domain.service.HarryBrowneService;
import io.smallrye.common.annotation.Blocking;
import io.smallrye.mutiny.Uni;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

@Blocking
@Path("/api/strategies/harry-browne")
public class HarryBrowneResource {

    @Inject
    HarryBrowneService service;

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    @Blocking
    public Uni<BacktestResponseDTO> getSimulation(@QueryParam("leverage") Float leverage) {
        return service.calculateCached(leverage != null ? leverage : 1.0f);
    }
}
