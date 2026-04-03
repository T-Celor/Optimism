package com.optimism.indicators.quadrant.infrastructure.rest;

import com.optimism.indicators.quadrant.domain.model.DataPoint;
import com.optimism.indicators.quadrant.domain.model.MatrixResponse;
import com.optimism.indicators.quadrant.domain.model.QuadrantPoint;
import com.optimism.indicators.quadrant.domain.service.QuadrantService;
import jakarta.inject.Inject;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

import java.util.List;
import java.util.stream.Collectors;

@Path("/api/indicators/quadrant")
@Produces(MediaType.APPLICATION_JSON)
public class QuadrantResource {

    @Inject
    QuadrantService matrixService;

    @GET
    public MatrixResponse getMatrix(
            @QueryParam("roc") @DefaultValue("1") int roc,
            @QueryParam("momentum") @DefaultValue("24") int momentum) {
        
        List<QuadrantPoint> domainHistory = matrixService.calculateMatrixCached(roc, momentum);
        
        List<DataPoint> entityHistory = domainHistory.stream()
            .map(p -> new DataPoint(p.date(), p.deltaGrowth(), p.deltaInflation(), p.x(), p.y(), p.quadrant(), p.action(), p.eventName()))
            .collect(Collectors.toList());
            
        DataPoint current = entityHistory.isEmpty() ? null : entityHistory.get(0);
        return new MatrixResponse(entityHistory, current, "Data successfully updated from FRED");
    }
}
