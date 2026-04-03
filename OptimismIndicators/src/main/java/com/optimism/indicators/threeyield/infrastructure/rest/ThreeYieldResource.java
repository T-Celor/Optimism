package com.optimism.indicators.threeyield.infrastructure.rest;

import com.optimism.indicators.threeyield.domain.model.ThreeYieldPoint;
import com.optimism.indicators.threeyield.domain.model.ThreeYieldResponse;
import com.optimism.indicators.threeyield.domain.service.ThreeYieldService;
import jakarta.inject.Inject;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

import java.util.List;

@Path("/api/indicators/three-yield")
@Produces(MediaType.APPLICATION_JSON)
public class ThreeYieldResource {

    @Inject
    ThreeYieldService yieldService;

    @GET
    public ThreeYieldResponse getYieldData(
            @QueryParam("smoothing") @DefaultValue("5") int smoothing) {
        
        List<ThreeYieldPoint> history = yieldService.calculateCached(smoothing);
        ThreeYieldPoint current = history.isEmpty() ? null : history.get(0);
        
        return new ThreeYieldResponse(history, current, "Data successfully updated from FRED");
    }
}
