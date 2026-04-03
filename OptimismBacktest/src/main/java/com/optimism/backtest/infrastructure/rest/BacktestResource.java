package com.optimism.backtest.infrastructure.rest;

import com.optimism.backtest.domain.model.BacktestMetrics;
import com.optimism.backtest.domain.model.BacktestResult;
import com.optimism.backtest.domain.model.BacktestStrategy;
import com.optimism.backtest.domain.model.CustomPortfolio;
import com.optimism.backtest.domain.model.MonteCarloSimulation; // Import MonteCarloSimulation
import com.optimism.backtest.domain.model.PortfolioAsset;
import com.optimism.backtest.domain.service.BacktestApplicationService;
import com.optimism.backtest.domain.service.BacktestService;
import com.optimism.backtest.domain.service.PortfolioService;
import com.optimism.backtest.domain.model.BacktestParams;
import io.smallrye.mutiny.Uni;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Path("/api/backtest")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class BacktestResource {

    @Inject
    PortfolioService portfolioService;
    @Inject
    BacktestService backtestService;
    @Inject
    BacktestApplicationService backtestApplicationService; // Inject the application service

    /** Create or update a portfolio */
    @POST
    public Response create(PortfolioDTO dto) {
        CustomPortfolio p = portfolioService.createOrUpdate(dto.userId, dto.name, dto.toAssets());
        return Response.ok(p).build();
    }

    @GET
    @Path("/{id}")
    public Response get(@PathParam("id") Long id) {
        CustomPortfolio p = portfolioService.find(id);
        if (p == null) return Response.status(Response.Status.NOT_FOUND).build();
        return Response.ok(p).build();
    }

    @GET
    @Path("/user/{userId}")
    public Response listByUser(@PathParam("userId") Long userId) {
        List<CustomPortfolio> list = portfolioService.listByUser(userId);
        return Response.ok(list).build();
    }

    @POST
    @Path("/{id}/backtest")
    public Response backtest(@PathParam("id") Long id, BacktestRequest req) {
        com.optimism.backtest.domain.model.CustomPortfolio p = portfolioService.find(id);
        if (p == null) return Response.status(Response.Status.NOT_FOUND).build();
        BacktestResult r = backtestService.runBacktest(p, req.startDate, req.endDate);
        return Response.ok(r).build();
    }

    @GET
    @Path("/{id}/backtest")
    public Response getBacktest(@PathParam("id") Long id) {
        // Retrieve the latest backtest result for the portfolio (if available)
        com.optimism.backtest.domain.model.BacktestResult r = backtestService.getResult(id);
        if (r == null) return Response.status(Response.Status.NOT_FOUND).build();
        return Response.ok(r).build();
    }

    @POST
    @Path("/simulate")
    public Uni<Response> simulate(BacktestSimulationRequest request) {
        // Determine overall start and end dates from the steps
        LocalDate overallStartDate = request.steps.stream()
                .map(s -> LocalDate.parse(s.startDate))
                .min(LocalDate::compareTo)
                .orElse(LocalDate.of(1900, 1, 1)); // Default if no steps

        LocalDate overallEndDate = LocalDate.now(); // Always simulate up to today

        // Convert DTO steps to domain AllocationStep
        List<BacktestParams.AllocationStep> allocationSteps = request.steps.stream()
                .map(s -> new BacktestParams.AllocationStep(
                        LocalDate.parse(s.startDate),
                        s.assets.stream()
                                .map(a -> new BacktestStrategy.AssetAllocation(a.ticker, a.weight, a.leverage))
                                .collect(Collectors.toList())
                ))
                .collect(Collectors.toList());

        BacktestParams params = new BacktestParams();
        params.initialCapital = request.initialCapital;
        params.accumulating = request.accumulating;
        params.benchmarkTicker = request.benchmarkTicker;
        params.rebalanceFrequency = BacktestStrategy.RebalanceFrequency.valueOf(request.rebalanceFrequency);
        params.rebalanceThreshold = request.rebalanceThreshold;
        params.isRelativeThreshold = request.isRelativeThreshold;
        params.steps = allocationSteps;
        
        return backtestApplicationService.runBacktest(params, overallStartDate, overallEndDate)
                .onItem().transform(metrics -> Response.ok(metrics).build());
    }

    @POST
    @Path("/monte-carlo")
    public Uni<Response> monteCarlo(BacktestSimulationRequest request, @QueryParam("simulations") @DefaultValue("5000") int simulations) {
        // Determine overall start and end dates from the steps
        LocalDate overallStartDate = request.steps.stream()
                .map(s -> LocalDate.parse(s.startDate))
                .min(LocalDate::compareTo)
                .orElse(LocalDate.of(1900, 1, 1)); // Default if no steps

        LocalDate overallEndDate = LocalDate.now(); // Always simulate up to today

        // Calculate horizonDays
        long horizonDays = java.time.temporal.ChronoUnit.DAYS.between(overallStartDate, overallEndDate);
        if (horizonDays <= 0) {
            return Uni.createFrom().item(Response.status(400).entity("Simulation period must be positive.").build());
        }

        // Convert DTO steps to domain StrategyStep for BacktestStrategy
        List<BacktestStrategy.StrategyStep> strategySteps = request.steps.stream()
                .map(s -> new BacktestStrategy.StrategyStep(
                        LocalDate.parse(s.startDate),
                        s.assets.stream()
                                .map(a -> new BacktestStrategy.AssetAllocation(a.ticker, a.weight, a.leverage))
                                .collect(Collectors.toList())
                ))
                .collect(Collectors.toList());

        BacktestStrategy strategy = new BacktestStrategy(
                request.initialCapital,
                request.accumulating,
                strategySteps,
                BacktestStrategy.RebalanceFrequency.valueOf(request.rebalanceFrequency),
                request.rebalanceThreshold,
                request.isRelativeThreshold
        );

        return backtestApplicationService.runMonteCarlo(strategy, simulations, (int) horizonDays)
                .onItem().transform(monteCarloSimulation -> Response.ok(monteCarloSimulation).build());
    }

    // DTO definitions
    public static class PortfolioDTO {
        public Long userId;
        public String name;
        public List<AssetDTO> assets;
        public List<PortfolioAsset> toAssets() {
            return assets.stream()
                .map(a -> {
                    PortfolioAsset pa = new PortfolioAsset();
                    pa.assetId = a.assetId;
                    pa.weight = a.weight;
                    return pa;
                })
                .collect(Collectors.toList());
        }
    }
    public static class AssetDTO {
        public String assetId;
        public java.math.BigDecimal weight;
    }
    public static class BacktestRequest {
        public String startDate; // ISO string e.g. "2023-01-01"
        public String endDate;
    }

    // New DTOs for /simulate and /monte-carlo endpoints
    public static class BacktestSimulationRequest {
        public float initialCapital;
        public boolean accumulating;
        public String benchmarkTicker;
        public String rebalanceFrequency; // Corresponds to BacktestStrategy.RebalanceFrequency enum name
        public Float rebalanceThreshold;
        public boolean isRelativeThreshold;
        public List<BacktestStepDTO> steps;
    }

    public static class BacktestStepDTO {
        public String startDate; // ISO date string
        public List<BacktestAssetAllocationDTO> assets;
    }

    public static class BacktestAssetAllocationDTO {
        public String ticker;
        public double weight;
        public double leverage;
    }
}