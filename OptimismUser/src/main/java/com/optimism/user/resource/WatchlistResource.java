package com.optimism.user.resource;

import com.optimism.user.entity.Watchlist;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Path("/api/watchlist")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class WatchlistResource {

    @GET
    @Path("/user/{userId}")
    public Response getUserWatchlist(@PathParam("userId") Long userId) {
        List<Watchlist> watchlist = Watchlist.findByUserId(userId);
        List<String> symbols = watchlist.stream()
            .map(w -> w.symbol)
            .collect(Collectors.toList());
        return Response.ok(symbols).build();
    }

    @POST
    @Path("/user/{userId}")
    @Transactional
    public Response addToWatchlist(@PathParam("userId") Long userId, Map<String, String> request) {
        String symbol = request.get("symbol");
        if (symbol == null || symbol.trim().isEmpty()) {
            return Response.status(400).entity(Map.of("error", "Symbol is required")).build();
        }

        Watchlist.addToWatchlist(userId, symbol);
        return Response.ok(Map.of("message", "Added to watchlist", "symbol", symbol)).build();
    }

    @DELETE
    @Path("/user/{userId}/{symbol}")
    @Transactional
    public Response removeFromWatchlist(@PathParam("userId") Long userId, @PathParam("symbol") String symbol) {
        Watchlist.removeFromWatchlist(userId, symbol);
        return Response.ok(Map.of("message", "Removed from watchlist", "symbol", symbol)).build();
    }
}
