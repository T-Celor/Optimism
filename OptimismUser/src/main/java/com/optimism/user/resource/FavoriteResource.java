package com.optimism.user.resource;

import com.optimism.user.entity.Favorite;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Path("/api/favorites")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class FavoriteResource {

    @GET
    @Path("/user/{userId}")
    public Response getUserFavorites(@PathParam("userId") Long userId) {
        List<Favorite> favorites = Favorite.findByUserId(userId);
        List<String> symbols = favorites.stream()
            .map(f -> f.symbol)
            .collect(Collectors.toList());
        return Response.ok(symbols).build();
    }

    @POST
    @Path("/user/{userId}")
    @Transactional
    public Response addFavorite(@PathParam("userId") Long userId, Map<String, String> request) {
        String symbol = request.get("symbol");
        if (symbol == null || symbol.trim().isEmpty()) {
            return Response.status(400).entity(Map.of("error", "Symbol is required")).build();
        }

        Favorite.addFavorite(userId, symbol);
        return Response.ok(Map.of("message", "Favorite added", "symbol", symbol)).build();
    }

    @DELETE
    @Path("/user/{userId}/{symbol}")
    @Transactional
    public Response removeFavorite(@PathParam("userId") Long userId, @PathParam("symbol") String symbol) {
        Favorite.removeFavorite(userId, symbol);
        return Response.ok(Map.of("message", "Favorite removed", "symbol", symbol)).build();
    }
}
