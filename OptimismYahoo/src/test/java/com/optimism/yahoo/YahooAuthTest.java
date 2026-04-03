package com.optimism.yahoo;

import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import com.optimism.yahoo.infrastructure.adapter.yahoo.YahooAuthService;
import com.optimism.yahoo.domain.port.StockDataSource;
import com.optimism.yahoo.domain.model.StockData;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.time.Duration;

@QuarkusTest
public class YahooAuthTest {

    @Inject
    YahooAuthService authService;

    @Inject
    StockDataSource stockDataSource;

    @Test
    public void testGetCrumb() {
        String crumb = authService.getCrumb();
        System.out.println("DEBUG: Retrieved Crumb -> " + crumb);
        
        assertNotNull(crumb, "Crumb should not be null");
        assertFalse(crumb.isEmpty(), "Crumb should not be empty");
    }

    @Test
    public void testFullDataFetchWithCrumb() {
        // This test uses the full adapter flow: Get Crumb -> Get Cookie -> Fetch Data
        String ticker = "AAPL";
        System.out.println("DEBUG: Testing data fetch for " + ticker);
        
        StockData result = stockDataSource.getStockData(ticker, false)
                .await().atMost(Duration.ofSeconds(30));
        
        assertNotNull(result, "Result should not be null");
        assertEquals(ticker, result.getTicker());
        assertFalse(result.getValues().isEmpty(), "Should have retrieved price data points");
        
        System.out.println("DEBUG: Successfully fetched " + result.getValues().size() + " data points for " + ticker);
        System.out.println("DEBUG: Last price -> " + result.getValues().get(result.getValues().size() - 1));
    }
}
