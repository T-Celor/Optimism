import com.optimism.guru.domain.model.GuruStockData;
import com.optimism.guru.domain.service.GuruStockService;
import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import jakarta.inject.Inject;

@QuarkusTest
public class GuruCallTest {

    @Inject
    GuruStockService guruStockService;

    @Test
    public void testGuruCall() {
        GuruStockData data = guruStockService.getStockData("AAPL");
        System.out.println("Data: " + data);
    }
}
