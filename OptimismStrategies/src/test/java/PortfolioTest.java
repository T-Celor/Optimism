import com.optimism.strategies.domain.model.BacktestResponseDTO;
import com.optimism.strategies.domain.service.ALMAT100BTCSIMService;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

@QuarkusTest
public class PortfolioTest {

    @Inject
    ALMAT100BTCSIMService service;

    @Test
    public void testALMAT100BTCSIM() {
        Float leverage = 1.0f;
        BacktestResponseDTO result = service.calculateCached(leverage).await().indefinitely();
        result.distribution().forEach(System.out::println);
    }
}
