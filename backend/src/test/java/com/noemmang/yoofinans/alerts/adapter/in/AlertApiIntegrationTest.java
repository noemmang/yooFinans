package com.noemmang.yoofinans.alerts.adapter.in;

import com.noemmang.yoofinans.ApiTestClient;
import com.noemmang.yoofinans.IntegrationTest;
import com.noemmang.yoofinans.alerts.application.AlertService;
import java.net.http.HttpResponse;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Alertas contra el servidor real: aviso al crear y en el Job, notificación publicada y acceso por usuario
@IntegrationTest
class AlertApiIntegrationTest {

    @LocalServerPort int port;
    @Autowired JdbcTemplate jdbcTemplate;
    @Autowired AlertService alertService;

    private ApiTestClient api;
    private Long instrumentId;

    // Instrumento propio con un cierre de 100
    @BeforeEach
    void setUp() {
        api = new ApiTestClient(port);
        String code = UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
        instrumentId = jdbcTemplate.queryForObject("insert into instruments (name, isin, ticker, instrument_type, "
                + "tracked_index, exchange_mic, currency, issuer) values ('Alert test', ?, ?, 'ETF', 'Test', 'XETR', 'EUR', 'Test') "
                + "returning id", Long.class, "IE" + code.substring(0, 9) + "1", code.substring(0, 6));
        addClose("2025-01-02", 100);
    }

    // La API confirma datos de verdad y la base es compartida: se borra el instrumento propio y lo que cuelga de él
    @AfterEach
    void deleteOwnData() {
        jdbcTemplate.update("delete from price_alerts where instrument_id = ?", instrumentId);
        jdbcTemplate.update("delete from market_prices where instrument_id = ?", instrumentId);
        jdbcTemplate.update("delete from instruments where id = ?", instrumentId);
    }

    private void addClose(String date, int close) {
        jdbcTemplate.update("insert into market_prices (instrument_id, price_date, close_price, currency, source, "
                + "validation_status) values (?, ?::date, ?, 'EUR', 'TEST', 'VALID')", instrumentId, date, close);
    }

    private HttpResponse<String> create(String token, String direction, int target) throws Exception {
        return api.send("POST", "/api/alerts", "{\"instrumentId\":" + instrumentId + ",\"direction\":\"" + direction
                + "\",\"targetPrice\":" + target + "}", token);
    }

    private String notifications(String token) throws Exception {
        return api.send("GET", "/api/notifications", null, token).body();
    }

    @Test
    void aPendingAlertTriggersWhenTheJobFindsAMatchingClose() throws Exception {
        String token = api.registerAndLogin();
        HttpResponse<String> response = create(token, "ABOVE", 110);
        assertEquals(201, response.statusCode(), response.body());
        assertTrue(response.body().contains("\"triggeredDate\":null"), response.body());

        addClose("2025-01-03", 115);
        addClose("2025-01-06", 90);
        alertService.checkPending();

        String list = api.send("GET", "/api/alerts", null, token).body();
        assertTrue(list.contains("\"triggeredDate\":\"2025-01-03\""), list);
        String inbox = notifications(token);
        assertTrue(inbox.contains("\"type\":\"PRICE_ABOVE\""), inbox);
        assertTrue(inbox.contains("\"eventDate\":\"2025-01-03\""), inbox);
    }

    @Test
    void anAlertAlreadyMetIsBornTriggered() throws Exception {
        String token = api.registerAndLogin();

        HttpResponse<String> response = create(token, "BELOW", 100);

        assertTrue(response.body().contains("\"triggeredDate\":\"2025-01-02\""), response.body());
        assertTrue(notifications(token).contains("\"type\":\"PRICE_BELOW\""), notifications(token));
    }

    @Test
    void onlyTheOwnerCanSeeAndDeleteAnAlert() throws Exception {
        String owner = api.registerAndLogin();
        String id = ApiTestClient.integerField(create(owner, "ABOVE", 200).body(), "id");
        String other = api.registerAndLogin();

        assertEquals("[]", api.send("GET", "/api/alerts", null, other).body());
        assertEquals(404, api.send("DELETE", "/api/alerts/" + id, null, other).statusCode());
        assertEquals(204, api.send("DELETE", "/api/alerts/" + id, null, owner).statusCode());
    }
}
