package com.noemmang.yoofinans.trading.adapter.in;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.noemmang.yoofinans.ApiTestClient;
import com.noemmang.yoofinans.IntegrationTest;
import com.noemmang.yoofinans.trading.application.FundOrderService;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

// Traspasos contra el servidor y la base reales: con fecha, como orden y restricciones
@IntegrationTest
class TransferApiIntegrationTest {

    private static final String SOURCE = "TRANSFER_TEST";

    @Value("${local.server.port}") int port;
    @Autowired JdbcTemplate jdbc;
    @Autowired FundOrderService service;

    private ApiTestClient api;
    private Long fromId;
    private Long toId;
    private String token;
    private String portfolioId;

    @BeforeEach
    void setUp() throws Exception {
        api = new ApiTestClient(port);
        fromId = jdbc.queryForObject("select id from instruments where isin = 'IE00B03HCZ61'", Long.class);
        toId = jdbc.queryForObject("select id from instruments where isin = 'IE0032126645'", Long.class);
        price(fromId, "2026-01-05", 50);
        price(toId, "2026-01-05", 20);
        token = api.registerAndLogin();
        HttpResponse<String> created = api.send("POST", "/api/portfolios",
                "{\"name\":\"Traspasos " + System.nanoTime() + "\"}", token);
        portfolioId = ApiTestClient.integerField(created.body(), "id");
        assertEquals(201, send("/transactions/buy",
                "{\"instrumentId\":" + fromId + ",\"amount\":100,\"tradeDate\":\"2026-01-05\"}").statusCode());
    }

    // La clase confirma datos: borra sus órdenes, operaciones y precios
    @AfterEach
    void cleanUp() {
        for (Long id : new Long[] {fromId, toId}) {
            jdbc.update("delete from fund_orders where instrument_id = ?", id);
            jdbc.update("delete from holdings where instrument_id = ?", id);
            jdbc.update("delete from transactions where instrument_id = ?", id);
        }
        jdbc.update("delete from market_prices where source = ?", SOURCE);
    }

    private void price(Long instrumentId, String date, int close) {
        jdbc.update("insert into market_prices (instrument_id, price_date, close_price, currency, source, "
                + "validation_status) values (?, cast(? as date), ?, 'EUR', ?, 'VALID')", instrumentId, date, close, SOURCE);
    }

    private HttpResponse<String> send(String path, String body) throws Exception {
        return api.send("POST", "/api/portfolios/" + portfolioId + path, body, token);
    }

    private String transferBody(String extra) {
        return "{\"fromInstrumentId\":" + fromId + ",\"toInstrumentId\":" + toId + ",\"percent\":100" + extra + "}";
    }

    private String holdings() throws Exception {
        return api.send("GET", "/api/portfolios/" + portfolioId + "/holdings", null, token).body();
    }

    @Test
    void transfersOnADateWithoutAddingMoney() throws Exception {
        HttpResponse<String> response = send("/transactions/transfer", transferBody(",\"tradeDate\":\"2026-01-05\""));

        assertEquals(201, response.statusCode(), response.body());
        assertTrue(holdings().contains("\"shares\":5.000000"), holdings());
        String summary = api.send("GET", "/api/portfolios/" + portfolioId + "/summary", null, token).body();
        assertTrue(summary.contains("\"invested\":100.00"), summary);
        assertTrue(summary.contains("\"withdrawn\":0.00"), summary);
    }

    @Test
    void placesATransferOrderAndExecutesItWithBothValues() throws Exception {
        HttpResponse<String> placed = send("/orders/transfer", transferBody(""));
        assertEquals(201, placed.statusCode(), placed.body());
        Long orderId = Long.valueOf(ApiTestClient.integerField(placed.body(), "id"));
        String date = jdbc.queryForObject("select valuation_date::text from fund_orders where id = ?",
                String.class, orderId);
        price(fromId, date, 60);
        price(toId, date, 30);

        service.execute(Long.valueOf(portfolioId), orderId);

        assertTrue(holdings().contains("\"shares\":4.000000"), holdings());
        assertEquals(1, jdbc.queryForObject("select count(*) from notifications where portfolio_id = ? "
                + "and notification_type = 'ORDER_TRANSFERRED'", Integer.class, Long.valueOf(portfolioId)));
    }

    @Test
    void rejectsATransferEntryWithoutItsOutgoingOperation() {
        assertThrows(DataIntegrityViolationException.class, () -> jdbc.update("insert into transactions "
                + "(portfolio_id, instrument_id, transaction_type, execution_date, price, price_source, shares, "
                + "gross_amount, fee, currency) values (?, ?, 'TRANSFER_IN', current_date, 1, 'X', 1, 1, 0, 'EUR')",
                Long.valueOf(portfolioId), toId));
    }
}
