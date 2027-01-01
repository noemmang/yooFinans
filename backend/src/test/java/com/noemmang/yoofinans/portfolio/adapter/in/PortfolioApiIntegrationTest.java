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

// API de carteras contra el servidor real: alta con importe de partida, acceso solo a las propias, validaciones, límite y autenticación
@IntegrationTest
class PortfolioApiIntegrationTest {

    @Value("${local.server.port}") int port;

    private ApiTestClient api;

    @BeforeEach
    void setUp() {
        api = new ApiTestClient(port);
    }

    // Cuerpo JSON de alta
    private static String portfolioJson(String name) {
        return "{\"name\":\"" + name + "\"}";
    }

    private HttpResponse<String> create(String token, String name) throws Exception {
        return api.send("POST", "/api/portfolios", portfolioJson(name), token);
    }

    @Test
    void createsAPortfolioInEuros() throws Exception {
        String token = api.registerAndLogin();

        HttpResponse<String> response = create(token, "Mi cartera");

        assertEquals(201, response.statusCode());
        assertTrue(response.body().contains("\"name\":\"Mi cartera\""));
        assertTrue(response.body().contains("\"currency\":\"EUR\""));
    }

    @Test
    void listsOnlyThePortfoliosOfTheLoggedUser() throws Exception {
        String tokenA = api.registerAndLogin();
        String tokenB = api.registerAndLogin();
        create(tokenA, "De A uno");
        create(tokenA, "De A dos");
        create(tokenB, "De B");

        String listOfA = api.send("GET", "/api/portfolios", null, tokenA).body();

        assertTrue(listOfA.contains("De A uno"));
        assertTrue(listOfA.contains("De A dos"));
        assertFalse(listOfA.contains("De B"));
    }

    @Test
    void readsAnOwnPortfolioById() throws Exception {
        String token = api.registerAndLogin();
        String id = ApiTestClient.integerField(create(token, "Mi cartera").body(), "id");

        HttpResponse<String> response = api.send("GET", "/api/portfolios/" + id, null, token);

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("\"name\":\"Mi cartera\""));
    }

    @Test
    void reportsNotFoundForThePortfolioOfAnotherUser() throws Exception {
        String owner = api.registerAndLogin();
        String other = api.registerAndLogin();
        String id = ApiTestClient.integerField(create(owner, "Mi cartera").body(), "id");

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
        create(token, "Mi cartera");

        HttpResponse<String> response = create(token, "MI CARTERA");

        assertEquals(409, response.statusCode());
        assertEquals("{\"code\":\"PORTFOLIO_NAME_ALREADY_USED\"}", response.body());
    }

    @Test
    void allowsTheSameNameForDifferentUsers() throws Exception {
        create(api.registerAndLogin(), "Mi cartera");

        assertEquals(201, create(api.registerAndLogin(), "Mi cartera").statusCode());
    }

    @Test
    void rejectsABlankOrTooLongName() throws Exception {
        String token = api.registerAndLogin();

        assertEquals(400, create(token, "  ").statusCode());
        assertEquals(400, create(token, "a".repeat(51)).statusCode());
    }

    @Test
    void rejectsAnEleventhPortfolio() throws Exception {
        String token = api.registerAndLogin();
        for (int i = 1; i <= 10; i++) {
            assertEquals(201, create(token, "Cartera " + i).statusCode());
        }

        HttpResponse<String> response = create(token, "Cartera 11");

        assertEquals(409, response.statusCode());
        assertEquals("{\"code\":\"PORTFOLIO_LIMIT_REACHED\"}", response.body());
    }

    @Test
    void deletesOnlyAnOwnPortfolio() throws Exception {
        String owner = api.registerAndLogin();
        String other = api.registerAndLogin();
        String id = ApiTestClient.integerField(create(owner, "Mi cartera").body(), "id");

        assertEquals(404, api.send("DELETE", "/api/portfolios/" + id, null, other).statusCode());
        assertEquals(204, api.send("DELETE", "/api/portfolios/" + id, null, owner).statusCode());
        assertEquals(404, api.send("GET", "/api/portfolios/" + id, null, owner).statusCode());
    }

    @Test
    void requiresAuthentication() throws Exception {
        HttpResponse<String> list = api.send("GET", "/api/portfolios", null, null);
        HttpResponse<String> create = create(null, "Mi cartera");

        assertEquals(401, list.statusCode());
        assertEquals("{\"code\":\"UNAUTHORIZED\"}", list.body());
        assertEquals(401, create.statusCode());
    }

    @Test
    void renamesOnlyAnOwnPortfolioAndRejectsARepeatedName() throws Exception {
        String owner = api.registerAndLogin();
        String other = api.registerAndLogin();
        String id = ApiTestClient.integerField(create(owner, "Primera").body(), "id");
        create(owner, "Segunda");
        String path = "/api/portfolios/" + id + "/name";

        assertEquals(404, api.send("PUT", path, portfolioJson("Ajena"), other).statusCode());
        assertEquals(409, api.send("PUT", path, portfolioJson("SEGUNDA"), owner).statusCode());
        assertEquals(400, api.send("PUT", path, portfolioJson(" "), owner).statusCode());
        assertEquals(200, api.send("PUT", path, portfolioJson("Nueva"), owner).statusCode());
        assertTrue(api.send("GET", "/api/portfolios/" + id, null, owner).body().contains("\"name\":\"Nueva\""));
    }
}
