package com.optimism.strategies.infrastructure.rest;

import com.optimism.strategies.domain.model.BacktestResponseDTO;
import com.optimism.strategies.domain.service.ALMAT100Service;
import io.smallrye.common.annotation.Blocking;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;

@Path("/api/strategies/almat100")
@ApplicationScoped
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ALMAT100Resource {

    @Inject ALMAT100Service service;

    @GET
    @Blocking
    public Uni<BacktestResponseDTO> getWthLeverage(@QueryParam("leverage") Float leverage) {
        return service.calculateCached(leverage);
    }
}
