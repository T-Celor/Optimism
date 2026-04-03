import com.optimism.valuation.infrastructure.resolver.InvestingUrlResolver;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.config.HttpClientConfig;
import io.restassured.http.ContentType;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.lessThan;

@QuarkusTest
class InvestingResourceE2ETest {

    @BeforeAll
    static void setup() {
        RestAssured.config = RestAssured.config().httpClient(HttpClientConfig.httpClientConfig().setParam("http.connection.timeout", 10000).setParam("http.socket.timeout", 10000));
    }

    @Test
    void shouldRetrieveFranceBondYieldEndToEnd() {
        float yield = given().contentType(ContentType.JSON)
                .when().get("/investing/bond/France")
                .then().statusCode(200)
                .extract().as(Float.class);
        org.junit.jupiter.api.Assertions.assertTrue(yield > 0f);
        org.junit.jupiter.api.Assertions.assertTrue(yield < 0.20f);
    }

    @Test
    void shouldRetrieveGermanyBondYieldEndToEnd() {
        float yield = given().contentType(ContentType.JSON)
                .when().get("/investing/bond/Germany")
                .then().statusCode(200)
                .extract().as(Float.class);
        org.junit.jupiter.api.Assertions.assertTrue(yield > 0f);
    }

    @Test
    void shouldRetrieveUnitedStatesBondYieldEndToEnd() {
        float yield = given().contentType(ContentType.JSON)
                .when().get("/investing/bond/United%20States")
                .then().statusCode(200)
                .extract().as(Float.class);
        org.junit.jupiter.api.Assertions.assertTrue(yield > 0f);
    }

}