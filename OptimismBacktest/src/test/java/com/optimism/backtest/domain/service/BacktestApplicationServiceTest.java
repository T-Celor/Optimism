package com.optimism.backtest.domain.service;

import com.optimism.backtest.domain.model.BacktestMetrics;
import com.optimism.backtest.domain.model.BacktestStrategy;
import com.optimism.backtest.domain.port.PriceDataProvider;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import io.smallrye.mutiny.Uni;
import io.smallrye.mutiny.helpers.test.UniAssertSubscriber;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
public class BacktestApplicationServiceTest {

    @Inject
    BacktestApplicationService backtestService;

    @Test
    public void testRunBacktestSuccess() {
        // 1. Setup Strategy
        LocalDate start = LocalDate.of(1800, 1, 1);
        List<BacktestStrategy.AssetAllocation> assets = List.of(
            new BacktestStrategy.AssetAllocation("AAPL", 0.6, 1.0),
            new BacktestStrategy.AssetAllocation("MSFT", 0.4, 1.0)
        );
        BacktestStrategy.StrategyStep step = new BacktestStrategy.StrategyStep(start, assets);
//        BacktestStrategy strategy = new BacktestStrategy(1000f, false, List.of(step),
//                BacktestStrategy.RebalanceFrequency.NONE, null, false, 1.0f);

        // 3. Execute
//        Uni<BacktestMetrics> resultUni = backtestService.runBacktest(strategy, "VTISIM");

        // 4. Assert
//        BacktestMetrics metrics = resultUni.subscribe().withSubscriber(UniAssertSubscriber.create())
//                .awaitItem()
//                .getItem();
//
//        assertNotNull(metrics);
    }
}
