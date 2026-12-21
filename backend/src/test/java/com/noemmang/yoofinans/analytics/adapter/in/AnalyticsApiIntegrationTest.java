package com.noemmang.yoofinans.analytics.adapter.in;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.noemmang.yoofinans.ApiTestClient;
import com.noemmang.yoofinans.IntegrationTest;
import com.noemmang.yoofinans.instruments.application.InstrumentRepository;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;

// Resumen y evolución por la API real: valores tras una compra y 404 para carteras ajenas
@IntegrationTest
class AnalyticsApiIntegrationTest {

    private static final String SOURCE = "ANALYTICS_API_TEST";

    @Value("${local.server.port}") int port;
    @Autowired JdbcTemplate jdbcTemplate;
    @Autowired InstrumentRepository instrumentRepository;

    private Long instrumentId;

    // La clase confirma datos de verdad, así que borra lo que crea
    @AfterEach
    void cleanUp() {
        jdbcTemplate.update("delete from holdings where instrument_id = ?", instrumentId);
        jdbcTemplate.update("delete from transactions where instrument_id = ?", instrumentId);
        jdbcTemplate.update("delete from market_prices where source = ?", SOURCE);
    }

    @Test
    void summarizesAPortfolioOnlyForItsOwner() throws Exception {
        instrumentId = instrumentRepository.findAll().get(0).getId();
        jdbcTemplate.update("insert into market_prices (instrument_id, price_date, close_price, currency, source, "
                + "validation_status) values (?, date '2026-12-04', 200, 'EUR', ?, 'VALID')", instrumentId, SOURCE);
        ApiTestClient api = new ApiTestClient(port);
        String token = api.registerAndLogin();
        String id = ApiTestClient.integerField(api.send("POST", "/api/portfolios",
                "{\"name\":\"Resumen\",\"initialCash\":1000}", token).body(), "id");
        assertEquals(201, api.send("POST", "/api/portfolios/" + id + "/transactions/buy",
                "{\"instrumentId\":" + instrumentId + ",\"amount\":400}", token).statusCode());

        HttpResponse<String> response = api.send("GET", "/api/portfolios/" + id + "/summary", null, token);

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("\"marketValue\":400.00"), response.body());
        assertTrue(response.body().contains("\"totalValue\":1000.00"), response.body());
        assertTrue(response.body().contains("\"weightPercent\":40.00"), response.body());
        String evolution = api.send("GET", "/api/portfolios/" + id + "/evolution", null, token).body();
        assertTrue(evolution.contains("\"date\":\"2026-12-04\""), evolution);
        assertTrue(evolution.contains("\"totalValue\":1000.00"), evolution);
        assertEquals(404, api.send("GET", "/api/portfolios/" + id + "/summary", null, api.registerAndLogin())
                .statusCode());
    }
}
