package com.optimism.valuation.infrastructure.rest;

import com.optimism.yahoo.infrastructure.adapter.yahoo.YahooAuthService;
import com.optimism.yahoo.infrastructure.adapter.yahoo.YahooFinanceClient;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.notNullValue;

@QuarkusTest
class ValuationResourceE2ETest {

    @Inject
    @RestClient
    YahooFinanceClient yahooFinanceClient;

    @Inject
    YahooAuthService yahooAuthService;

    @Test
    void shouldEvaluateAirbusEndToEnd() {
        given().contentType(ContentType.JSON)
                .when().get("/valuation/SONY")
                .then().statusCode(200)
                .log().all()
                // Derived Metrics
                .body("derivedMetrics.capitalInvested", notNullValue())
                .body("derivedMetrics.nopat", notNullValue())
                .body("derivedMetrics.roic", notNullValue())
                .body("derivedMetrics.wacc", notNullValue())
                .body("derivedMetrics.evaYield", notNullValue())
                // Inputs
                .body("inputs.price", notNullValue())
                .body("inputs.marketCap", notNullValue())
                .body("inputs.totalDebt", notNullValue())
                .body("inputs.cash", notNullValue())
                .body("inputs.ebitda", notNullValue())
                .body("inputs.netIncome", notNullValue())
                .body("inputs.totalRevenue", notNullValue())
                .body("inputs.bookValue", notNullValue())
                .body("inputs.sharesOutstanding", notNullValue())
                .body("inputs.beta", notNullValue())
                .body("inputs.taxRate", notNullValue())
                .body("inputs.interestExpense", notNullValue())
                .body("inputs.peTtm", notNullValue())
                // Scores
                .body("scores.qualityScore", notNullValue())
                .body("scores.valueScore", notNullValue())
                .body("scores.momentumScore", notNullValue())
                .body("scores.profitabilityScore", notNullValue())
                .body("scores.financialStrengthScore", notNullValue())
                .body("scores.growthScore", notNullValue())
                .body("scores.moatScore", notNullValue())
                .body("status", notNullValue());
    }


    @Test
    void debugYahooQuoteSummaryResponse() {
        String symbol = "AIR.PA";
        String modules = "summaryProfile,financialData,defaultKeyStatistics,price,incomeStatementHistory,balanceSheetHistory";

        Response response = null; // Declare Response outside try-catch for finally block

        try {
            String crumb = yahooAuthService.getCrumb();
            String cookie = yahooAuthService.getCookie();

            // Make the actual call to the Yahoo Finance client
            response = yahooFinanceClient.getQuoteSummaryAsString(
                    symbol,
                    modules,
                    crumb,
                    cookie
            ).await().indefinitely();

            System.out.println("Yahoo Quote Summary Raw Response for " + symbol + ":");
            System.out.println("Status: " + response.getStatus());
            System.out.println("Headers: " + response.getHeaders());
            System.out.println("Body: " + response.readEntity(String.class)); // Read entity as String

        } catch (Exception e) {
            System.err.println("Error fetching Yahoo Quote Summary for " + symbol + ": " + e.getMessage());
            e.printStackTrace();
        } finally {
            if (response != null) {
                response.close(); // Close the response to release resources
            }
        }
    }
}
