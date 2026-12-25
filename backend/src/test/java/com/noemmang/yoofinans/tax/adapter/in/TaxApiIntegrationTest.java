package com.noemmang.yoofinans.tax.adapter.in;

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

// Estimación fiscal por la API real: impuesto tras una venta con ganancia y 404 para carteras ajenas
@IntegrationTest
class TaxApiIntegrationTest {

    private static final String SOURCE = "TAX_API_TEST";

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
    void estimatesTheTaxOfASaleOnlyForItsOwner() throws Exception {
        instrumentId = instrumentRepository.findAll().get(0).getId();
        insertPrice("2026-03-02", 200);
        insertPrice("2026-06-01", 250);
        ApiTestClient api = new ApiTestClient(port);
        String token = api.registerAndLogin();
        String id = ApiTestClient.integerField(api.send("POST", "/api/portfolios",
                "{\"name\":\"Fiscal\"}", token).body(), "id");
        String base = "/api/portfolios/" + id;
        assertEquals(201, api.send("POST", base + "/transactions/buy",
                "{\"instrumentId\":" + instrumentId + ",\"amount\":400,\"tradeDate\":\"2026-03-02\"}", token)
                .statusCode());
        assertEquals(201, api.send("POST", base + "/transactions/sell",
                "{\"instrumentId\":" + instrumentId + ",\"shares\":2,\"tradeDate\":\"2026-06-01\"}", token)
                .statusCode());

        HttpResponse<String> response = api.send("GET", base + "/tax", null, token);

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("\"year\":2026"), response.body());
        assertTrue(response.body().contains("\"taxableBase\":100.00"), response.body());
        assertTrue(response.body().contains("\"estimatedTax\":19.00"), response.body());
        assertEquals(404, api.send("GET", base + "/tax", null, api.registerAndLogin()).statusCode());
    }

    private void insertPrice(String date, int price) {
        jdbcTemplate.update("insert into market_prices (instrument_id, price_date, close_price, currency, source, "
                + "validation_status) values (?, ?::date, ?, 'EUR', ?, 'VALID')", instrumentId, date, price, SOURCE);
    }
}
