package com.optimism.screener.infrastructure.resource;

import com.optimism.user.entity.Portfolio;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Path("/api/portfolio")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class PortfolioResource {

    @GET
    @Path("/user/{userId}")
    public Response getUserPortfolio(@PathParam("userId") Long userId) {
        List<Portfolio> portfolio = Portfolio.findByUserId(userId);
        List<String> symbols = portfolio.stream()
            .map(p -> p.symbol)
            .collect(Collectors.toList());
        return Response.ok(symbols).build();
    }

    @POST
    @Path("/user/{userId}")
    @Transactional
    public Response addToPortfolio(@PathParam("userId") Long userId, Map<String, String> request) {
        String symbol = request.get("symbol");
        if (symbol == null || symbol.trim().isEmpty()) {
            return Response.status(400).entity(Map.of("error", "Symbol is required")).build();
        }

        Portfolio.addToPortfolio(userId, symbol);
        return Response.ok(Map.of("message", "Added to portfolio", "symbol", symbol)).build();
    }

    @DELETE
    @Path("/user/{userId}/{symbol}")
    @Transactional
    public Response removeFromPortfolio(@PathParam("userId") Long userId, @PathParam("symbol") String symbol) {
        Portfolio.removeFromPortfolio(userId, symbol);
        return Response.ok(Map.of("message", "Removed from portfolio", "symbol", symbol)).build();
    }
}
