package com.optimism.user.infrastructure.rest;

import com.optimism.user.domain.service.WatchlistService;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.Map;

@Path("/api/watchlist")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class WatchlistResource {

    @Inject
    WatchlistService watchlistService;

    @GET
    @Path("/user/{userId}")
    public Response getUserWatchlist(@PathParam("userId") Long userId) {
        return Response.ok(watchlistService.getUserWatchlist(userId)).build();
    }

    @POST
    @Path("/user/{userId}")
    public Response addToWatchlist(@PathParam("userId") Long userId, Map<String, String> request) {
        String symbol = request.get("symbol");
        try {
            watchlistService.addToWatchlist(userId, symbol);
            return Response.ok(Map.of("message", "Added to watchlist", "symbol", symbol)).build();
        } catch (IllegalArgumentException e) {
            return Response.status(400).entity(Map.of("error", e.getMessage())).build();
        }
    }

    @DELETE
    @Path("/user/{userId}/{symbol}")
    public Response removeFromWatchlist(@PathParam("userId") Long userId, @PathParam("symbol") String symbol) {
        watchlistService.removeFromWatchlist(userId, symbol);
        return Response.ok(Map.of("message", "Removed from watchlist", "symbol", symbol)).build();
    }
}
