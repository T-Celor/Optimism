package com.optimism.indicators.ratio.infrastructure.rest;

import com.optimism.indicators.ratio.domain.model.RatioPoint;
import com.optimism.indicators.ratio.domain.service.RatioIndicatorService;
import io.smallrye.mutiny.Uni;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import java.util.List;

@Path("/api/indicators/ratios")
@Produces(MediaType.APPLICATION_JSON)
public class RatioIndicatorResource {

    @Inject
    RatioIndicatorService ratioService;

    @GET
    @Path("/gold-oil")
    public Uni<List<RatioPoint>> getGoldOilRatio() {
        return ratioService.getGoldOilRatio();
    }

    @GET
    @Path("/vti-gold")
    public Uni<List<RatioPoint>> getVtiGoldRatio() {
        return ratioService.getVtiGoldRatio();
    }

    @GET
    @Path("/vti-oil")
    public Uni<List<RatioPoint>> getVtiOilRatio() {
        return ratioService.getVtiOilRatio();
    }

    @GET
    @Path("/vix")
    public Uni<List<RatioPoint>> getVixData() {
        return ratioService.getVixData();
    }
}
