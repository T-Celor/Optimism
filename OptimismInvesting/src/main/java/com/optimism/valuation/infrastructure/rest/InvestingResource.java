package com.optimism.valuation.infrastructure.rest;

import com.optimism.valuation.domain.port.SovereignBondYieldProvider;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import java.math.BigDecimal;

@Path("/investing")
@Produces(MediaType.APPLICATION_JSON)
public class InvestingResource {

    @Inject
    SovereignBondYieldProvider provider;

    @GET
    @Path("/bond/{country}")
    public BigDecimal getBondYield(
            @PathParam("country") String country
    ) {
        return provider.get10YearYield(country);
    }
}