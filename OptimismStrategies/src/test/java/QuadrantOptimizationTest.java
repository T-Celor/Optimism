import com.optimism.strategies.domain.service.QuadrantStrategyService;
import com.optimism.strategies.domain.model.BacktestResponseDTO;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@QuarkusTest
public class QuadrantOptimizationTest {

    @Inject
    QuadrantStrategyService service;

//    @Test
//    public void optimizeQuadrantParameters() {
//        List<OptimizationResult> results = new ArrayList<>();
//
//        System.out.println("Starting Quadrant Optimization (ROC/Momentum from 1 to 36)...");
//
//        for (int roc = 1; roc <= 36; roc++) {
//            for (int momentum = 1; momentum <= 36; momentum++) {
//                try {
//                    BacktestResponseDTO response = service.calculate(1.0f, roc, momentum)
//                            .await().indefinitely();
//
//                    if (response != null && response.cagr() != 0) {
//                        results.add(new OptimizationResult(roc, momentum, response.cagr()));
//                    }
//                } catch (Exception e) {
//                    // Skip failures for specific parameter combinations
//                }
//            }
//            System.out.println("Finished ROC period: " + roc);
//        }
//
//        System.out.println("\n--- TOP 20 RESULTS SORTED BY CAGR ---");
//        results.stream()
//                .sorted(Comparator.comparing(OptimizationResult::cagr).reversed())
//                .limit(20)
//                .forEach(res -> System.out.printf("ROC: %d | Momentum: %d | CAGR: %.2f%%\n",
//                        res.roc, res.momentum, res.cagr * 100));
//
//        if (!results.isEmpty()) {
//            OptimizationResult best = results.stream()
//                    .max(Comparator.comparing(OptimizationResult::cagr))
//                    .orElseThrow();
//            System.out.println("\n--- BEST PARAMETERS ---");
//            System.out.printf("BEST ROC: %d\n", best.roc);
//            System.out.printf("BEST MOMENTUM: %d\n", best.momentum);
//            System.out.printf("MAX CAGR: %.2f%%\n", best.cagr * 100);
//        }
//    }

    @Test
    public void optimizeQuadrantParameters() {
        float leverage1 = 1.0f;
        float leverage2 = 2.0f;

        float best1 = optimizeWithLeverage(leverage1);
        float best2 = optimizeWithLeverage(leverage2);

        System.out.println("\n--- COMPARISON: Leverage " + leverage1 + " vs " + leverage2 + " ---");
        System.out.printf("Leverage %.1f -  CAGR: %.2f%%\n",
                leverage1, best1 * 100);
        System.out.printf("Leverage %.1f - CAGR: %.2f%%\n",
                leverage2, best2 * 100);

    }

    private float optimizeWithLeverage(float leverage) {
        return service.calculate(leverage)
                .await().indefinitely().cagr();
    }

}
