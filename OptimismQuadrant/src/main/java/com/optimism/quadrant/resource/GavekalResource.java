package com.optimism.quadrant.resource;

import com.optimism.quadrant.entity.MatrixResponse;
import com.optimism.quadrant.service.GavekalService;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("/gavekal")
public class GavekalResource {

    @Inject
    GavekalService service;

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public MatrixResponse getMatrix() {
        return service.getCurrentMatrix();
    }
}