package com.optimism.valuation.infrastructure.rest;

import com.optimism.valuation.domain.model.ValuationData;
import com.optimism.valuation.domain.service.ValuationApplicationService;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("/valuation")
@Produces(MediaType.APPLICATION_JSON)
public class ValuationResource {

    @Inject
    ValuationApplicationService service;

    @GET
    @Path("/{symbol}")
    public ValuationData evaluate(@PathParam("symbol") String symbol) {
        return service.evaluate(symbol);
    }
}
