import com.optimism.strategies.domain.service.HarryBrowneService;
import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import jakarta.inject.Inject;

@QuarkusTest
public class HarryBrowne {

    @Inject
    HarryBrowneService service;

    @Test
    public void testHarryBrowneStrategy() {
        service.calculate(1.0f).await().indefinitely();
    }
}
