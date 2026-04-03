package com.optimism.strategies.infrastructure.rest;

import com.optimism.strategies.domain.model.BacktestResponseDTO;
import com.optimism.strategies.domain.service.MacroRegimeStrategyService;
import io.smallrye.common.annotation.Blocking;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;

@Path("/api/strategies/macro-regime")
@ApplicationScoped
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class MacroRegimeResource {

    @Inject
    MacroRegimeStrategyService strategyService;

    @GET
    @Blocking
    public Uni<BacktestResponseDTO> get(@QueryParam("leverage") @DefaultValue("1") int leverage) {
        return strategyService.calculateCached(leverage);
    }
}
