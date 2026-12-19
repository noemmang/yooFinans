package com.noemmang.yoofinans.portfolio.adapter.in;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.noemmang.yoofinans.ApiTestClient;
import com.noemmang.yoofinans.IntegrationTest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;

// API de carteras contra el servidor real: alta con saldo, acceso solo a las propias, validaciones, límite y autenticación
@IntegrationTest
class PortfolioApiIntegrationTest {

    @Value("${local.server.port}") int port;

    private ApiTestClient api;

    @BeforeEach
    void setUp() {
        api = new ApiTestClient(port);
    }

    // Cuerpo JSON de alta; el saldo va sin comillas porque es un número
    private static String portfolioJson(String name, String initialCash) {
        return "{\"name\":\"" + name + "\",\"initialCash\":" + initialCash + "}";
    }

    private HttpResponse<String> create(String token, String name, String initialCash) throws Exception {
        return api.send("POST", "/api/portfolios", portfolioJson(name, initialCash), token);
    }

    @Test
    void createsAPortfolioWithTheFullInitialCashAsBalance() throws Exception {
        String token = api.registerAndLogin();

        HttpResponse<String> response = create(token, "Mi cartera", "10000");

        assertEquals(201, response.statusCode());
        assertTrue(response.body().contains("\"name\":\"Mi cartera\""));
        assertTrue(response.body().contains("\"currency\":\"EUR\""));
        assertTrue(response.body().contains("\"initialCash\":10000.00"));
        assertTrue(response.body().contains("\"cashBalance\":10000.00"));
    }

    @Test
    void listsOnlyThePortfoliosOfTheLoggedUser() throws Exception {
        String tokenA = api.registerAndLogin();
        String tokenB = api.registerAndLogin();
        create(tokenA, "De A uno", "100");
        create(tokenA, "De A dos", "200");
        create(tokenB, "De B", "300");

        String listOfA = api.send("GET", "/api/portfolios", null, tokenA).body();

        assertTrue(listOfA.contains("De A uno"));
        assertTrue(listOfA.contains("De A dos"));
        assertFalse(listOfA.contains("De B"));
    }

    @Test
    void readsAnOwnPortfolioById() throws Exception {
        String token = api.registerAndLogin();
        String id = ApiTestClient.integerField(create(token, "Mi cartera", "100").body(), "id");

        HttpResponse<String> response = api.send("GET", "/api/portfolios/" + id, null, token);

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("\"name\":\"Mi cartera\""));
    }

    @Test
    void reportsNotFoundForThePortfolioOfAnotherUser() throws Exception {
        String owner = api.registerAndLogin();
        String other = api.registerAndLogin();
        String id = ApiTestClient.integerField(create(owner, "Mi cartera", "100").body(), "id");

        HttpResponse<String> response = api.send("GET", "/api/portfolios/" + id, null, other);

        assertEquals(404, response.statusCode());
        assertEquals("{\"code\":\"PORTFOLIO_NOT_FOUND\"}", response.body());
    }

    @Test
    void reportsNotFoundForAnUnknownPortfolio() throws Exception {
        String token = api.registerAndLogin();

        HttpResponse<String> response = api.send("GET", "/api/portfolios/999999999", null, token);

        assertEquals(404, response.statusCode());
        assertEquals("{\"code\":\"PORTFOLIO_NOT_FOUND\"}", response.body());
    }

    @Test
    void rejectsADuplicateNameIgnoringCase() throws Exception {
        String token = api.registerAndLogin();
        create(token, "Mi cartera", "100");

        HttpResponse<String> response = create(token, "MI CARTERA", "100");

        assertEquals(409, response.statusCode());
        assertEquals("{\"code\":\"PORTFOLIO_NAME_ALREADY_USED\"}", response.body());
    }

    @Test
    void allowsTheSameNameForDifferentUsers() throws Exception {
        create(api.registerAndLogin(), "Mi cartera", "100");

        assertEquals(201, create(api.registerAndLogin(), "Mi cartera", "100").statusCode());
    }

    @Test
    void rejectsInitialCashOutOfRangeOrWithTooManyDecimals() throws Exception {
        String token = api.registerAndLogin();

        for (String invalidCash : new String[] { "0", "-5", "10000000.01", "10.001" }) {
            HttpResponse<String> response = create(token, "Cartera", invalidCash);
            assertEquals(400, response.statusCode(), invalidCash);
            assertEquals("{\"code\":\"VALIDATION_ERROR\"}", response.body());
        }
    }

    @Test
    void rejectsABlankOrTooLongName() throws Exception {
        String token = api.registerAndLogin();

        assertEquals(400, create(token, "  ", "100").statusCode());
        assertEquals(400, create(token, "a".repeat(51), "100").statusCode());
    }

    @Test
    void rejectsAMissingInitialCash() throws Exception {
        String token = api.registerAndLogin();

        HttpResponse<String> response = api.send("POST", "/api/portfolios", "{\"name\":\"Cartera\"}", token);

        assertEquals(400, response.statusCode());
        assertEquals("{\"code\":\"VALIDATION_ERROR\"}", response.body());
    }

    @Test
    void rejectsAnEleventhPortfolio() throws Exception {
        String token = api.registerAndLogin();
        for (int i = 1; i <= 10; i++) {
            assertEquals(201, create(token, "Cartera " + i, "100").statusCode());
        }

        HttpResponse<String> response = create(token, "Cartera 11", "100");

        assertEquals(409, response.statusCode());
        assertEquals("{\"code\":\"PORTFOLIO_LIMIT_REACHED\"}", response.body());
    }

    @Test
    void requiresAuthentication() throws Exception {
        HttpResponse<String> list = api.send("GET", "/api/portfolios", null, null);
        HttpResponse<String> create = create(null, "Mi cartera", "100");

        assertEquals(401, list.statusCode());
        assertEquals("{\"code\":\"UNAUTHORIZED\"}", list.body());
        assertEquals(401, create.statusCode());
    }
}