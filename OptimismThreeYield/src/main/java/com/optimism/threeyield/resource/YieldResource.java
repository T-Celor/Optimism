package com.optimism.threeyield.resource;

import com.optimism.threeyield.entity.YieldResponse;
import com.optimism.threeyield.service.YieldService;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("/yield-strategy")
public class YieldResource {

    @Inject
    YieldService yieldService;

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public YieldResponse getStrategy() {
        return yieldService.getYieldStrategy();
    }
}