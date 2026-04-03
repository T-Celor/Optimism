package com.optimism.screener.resource;

import com.optimism.screener.cache.DailyCache;
import com.optimism.screener.cache.MyCache;
import com.optimism.screener.entity.StockMetrics;
import com.optimism.screener.service.GuruFocusService;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Path("/api")
@Produces(MediaType.APPLICATION_JSON)
public class StockResource {

    @Inject
    GuruFocusService service;

    @Inject
    MyCache cache;

    @GET
    @Path("/stocks")
    public List<StockMetrics> getStocks(@QueryParam("symbols") String symbols) {
        if (symbols == null || symbols.isBlank()) return List.of();

        return Arrays.stream(symbols.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(service::getAllMetrics)
                .collect(Collectors.toList());
    }

    @GET
    @Path("/stocks/cached")
    public List<StockMetrics> getAllCachedStocks() {
        return cache.retrieveAll();
    }

    @GET
    @Path("/stocks/failed")
    public List<StockMetrics> getFailedStocks() {
        List<StockMetrics> all = cache.retrieveAll();
        return all.stream()
                .filter(s -> s.status != null && s.status.contains("Error"))
                .collect(Collectors.toList());
    }

    @POST
    @Path("/stocks/retry/{symbol}")
    public StockMetrics retryStock(@PathParam("symbol") String symbol) {
        return service.getAllMetrics(symbol);
    }

    @POST
    @Path("/clear-cache")
    public void clearCache() {
        cache.clear();
    }

    @POST
    @Path("/stocks/save-to-db")
    @Transactional
    public String saveCacheToDatabase() {
        LocalDate today = LocalDate.now();
        cache.saveToDatabase(today);
        return "Saved " + cache.retrieveAll().size() + " stocks to database for " + today;
    }

    @GET
    @Path("/stocks/db/{date}")
    public List<DailyCache> getStocksByDate(@PathParam("date") String dateStr) {
        LocalDate date = LocalDate.parse(dateStr);
        return DailyCache.findByDate(date);
    }

    // ────────────────────────────────────────────────
    // NEW: DELETE endpoint – remove today's cache
    // ────────────────────────────────────────────────
    @DELETE
    @Path("/stocks/db/today")
    @Transactional
    public Response deleteTodayCache() {
        LocalDate today = LocalDate.now();
        long deletedCount = DailyCache.deleteByDate(today);

        if (deletedCount == 0) {
            return Response.ok("No cache entries found for today (" + today + ")").build();
        }

        return Response.ok("Successfully deleted " + deletedCount + " cache entries for " + today).build();
    }

    // Optional: more general DELETE by any date
    @DELETE
    @Path("/stocks/db/{date}")
    @Transactional
    public Response deleteCacheByDate(@PathParam("date") String dateStr) {
        LocalDate date = LocalDate.parse(dateStr);
        long deletedCount = DailyCache.deleteByDate(date);

        if (deletedCount == 0) {
            return Response.ok("No cache entries found for " + date).build();
        }

        return Response.ok("Deleted " + deletedCount + " entries for " + date).build();
    }
}