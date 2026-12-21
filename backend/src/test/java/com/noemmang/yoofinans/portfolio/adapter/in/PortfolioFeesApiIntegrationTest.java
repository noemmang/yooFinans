package com.noemmang.yoofinans.portfolio.adapter.in;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.noemmang.yoofinans.ApiTestClient;
import com.noemmang.yoofinans.IntegrationTest;
import java.net.http.HttpResponse;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;

// API de comisiones de una cartera contra el servidor real: valores iniciales, cambio, validaciones, acceso solo a las propias y autenticación
@IntegrationTest
class PortfolioFeesApiIntegrationTest {

    @Value("${local.server.port}") int port;

    private ApiTestClient api;

    @BeforeEach
    void setUp() {
        api = new ApiTestClient(port);
    }

    private String createPortfolio(String token) throws Exception {
        HttpResponse<String> created = api.send("POST", "/api/portfolios", "{\"name\":\"Mi cartera\",\"initialCash\":1000}", token);
        assertEquals(201, created.statusCode());
        return ApiTestClient.integerField(created.body(), "id");
    }

    private HttpResponse<String> putFees(String token, String id, String buyFixed, String buyPercent, String sellFixed,
                                         String sellPercent) throws Exception {
        String json = "{\"buyFixed\":" + buyFixed + ",\"buyPercent\":" + buyPercent + ",\"sellFixed\":" + sellFixed
                + ",\"sellPercent\":" + sellPercent + "}";
        return api.send("PUT", "/api/portfolios/" + id + "/fees", json, token);
    }

    @Test
    void aNewPortfolioHasNoFees() throws Exception {
        String token = api.registerAndLogin();

        HttpResponse<String> response = api.send("POST", "/api/portfolios", "{\"name\":\"Mi cartera\",\"initialCash\":1000}", token);

        assertTrue(response.body().contains("\"buyFixed\":0.00"));
        assertTrue(response.body().contains("\"buyPercent\":0.0000"));
        assertTrue(response.body().contains("\"sellFixed\":0.00"));
        assertTrue(response.body().contains("\"sellPercent\":0.0000"));
    }

    @Test
    void updatesTheFeesAndTheyAreReadBack() throws Exception {
        String token = api.registerAndLogin();
        String id = createPortfolio(token);

        HttpResponse<String> response = putFees(token, id, "1", "0.25", "2.5", "0");

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("\"buyFixed\":1.00"));
        assertTrue(response.body().contains("\"buyPercent\":0.2500"));
        assertTrue(response.body().contains("\"sellFixed\":2.50"));
        String reloaded = api.send("GET", "/api/portfolios/" + id, null, token).body();
        assertTrue(reloaded.contains("\"buyPercent\":0.2500"));
        assertTrue(reloaded.contains("\"sellFixed\":2.50"));
    }

    @Test
    void rejectsFeesOutOfRangeOrWithTooManyDecimals() throws Exception {
        String token = api.registerAndLogin();
        String id = createPortfolio(token);

        List<HttpResponse<String>> responses = List.of(
                putFees(token, id, "1000.01", "0", "0", "0"), putFees(token, id, "0", "10.5", "0", "0"),
                putFees(token, id, "-1", "0", "0", "0"), putFees(token, id, "0", "0", "1.001", "0"),
                putFees(token, id, "0", "0", "0", "0.00001"));

        for (HttpResponse<String> response : responses) {
            assertEquals(400, response.statusCode());
            assertTrue(response.body().contains("\"code\":\"VALIDATION_ERROR\""));
        }
    }

    @Test
    void rejectsAMissingFee() throws Exception {
        String token = api.registerAndLogin();
        String id = createPortfolio(token);

        HttpResponse<String> response = api.send("PUT", "/api/portfolios/" + id + "/fees", "{\"buyFixed\":1}", token);

        assertEquals(400, response.statusCode());
    }

    @Test
    void reportsNotFoundForThePortfolioOfAnotherUser() throws Exception {
        String owner = api.registerAndLogin();
        String other = api.registerAndLogin();
        String id = createPortfolio(owner);

        HttpResponse<String> response = putFees(other, id, "1", "0", "1", "0");

        assertEquals(404, response.statusCode());
        assertTrue(response.body().contains("\"code\":\"PORTFOLIO_NOT_FOUND\""));
    }

    @Test
    void requiresAuthentication() throws Exception {
        HttpResponse<String> response = putFees(null, "1", "1", "0", "1", "0");

        assertEquals(401, response.statusCode());
        assertTrue(response.body().contains("\"code\":\"UNAUTHORIZED\""));
    }
}
