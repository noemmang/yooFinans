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

// Órdenes de fondos contra el servidor y la base reales: alta, ejecución, anulación y restricciones
@IntegrationTest
class FundOrderApiIntegrationTest {

    private static final String SOURCE = "FUND_ORDER_TEST";

    @Value("${local.server.port}") int port;
    @Autowired JdbcTemplate jdbc;
    @Autowired FundOrderService service;

    private ApiTestClient api;
    private Long fundId;
    private String token;
    private String portfolioId;

    @BeforeEach
    void setUp() throws Exception {
        api = new ApiTestClient(port);
        fundId = jdbc.queryForObject("select id from instruments where isin = 'IE00B03HCZ61'", Long.class);
        token = api.registerAndLogin();
        HttpResponse<String> created = api.send("POST", "/api/portfolios",
                "{\"name\":\"Fondos " + System.nanoTime() + "\"}", token);
        portfolioId = ApiTestClient.integerField(created.body(), "id");
    }

    // La clase confirma datos: borra sus órdenes, operaciones y precios
    @AfterEach
    void cleanUp() {
        jdbc.update("delete from fund_orders where instrument_id = ?", fundId);
        jdbc.update("delete from holdings where instrument_id = ?", fundId);
        jdbc.update("delete from transactions where instrument_id = ?", fundId);
        jdbc.update("delete from market_prices where source = ?", SOURCE);
    }

    private HttpResponse<String> post(String path, String amountField) throws Exception {
        return api.send("POST", "/api/portfolios/" + portfolioId + path,
                "{\"instrumentId\":" + fundId + "," + amountField + "}", token);
    }

    @Test
    void placesAnOrderAndExecutesItWhenTheNetAssetValueArrives() throws Exception {
        HttpResponse<String> placed = post("/orders/buy", "\"amount\":100");
        assertEquals(201, placed.statusCode());
        assertTrue(placed.body().contains("\"status\":\"PENDING\""));
        String orderId = ApiTestClient.integerField(placed.body(), "id");

        jdbc.update("insert into market_prices (instrument_id, price_date, close_price, currency, source, "
                + "validation_status) select instrument_id, valuation_date, 50, 'EUR', ?, 'VALID' "
                + "from fund_orders where id = ?", SOURCE, Long.valueOf(orderId));
        service.execute(Long.valueOf(portfolioId), Long.valueOf(orderId));

        String holdings = api.send("GET", "/api/portfolios/" + portfolioId + "/holdings", null, token).body();
        assertTrue(holdings.contains("\"shares\":2.000000"), holdings);
        assertEquals("[]", api.send("GET", "/api/portfolios/" + portfolioId + "/orders", null, token).body());
        assertEquals(1, jdbc.queryForObject("select count(*) from notifications where portfolio_id = ? "
                + "and notification_type = 'ORDER_BOUGHT'", Integer.class, Long.valueOf(portfolioId)));
    }

    @Test
    void requiresAnOrderToTradeAFundWithoutDate() throws Exception {
        HttpResponse<String> response = post("/transactions/buy", "\"amount\":100");

        assertEquals(409, response.statusCode());
        assertTrue(response.body().contains("FUND_REQUIRES_ORDER"), response.body());
    }

    @Test
    void cancelsAPendingOrder() throws Exception {
        String orderId = ApiTestClient.integerField(post("/orders/buy", "\"amount\":100").body(), "id");

        assertEquals(204, api.send("DELETE", "/api/portfolios/" + portfolioId + "/orders/" + orderId, null, token)
                .statusCode());
    }

    @Test
    void rejectsABuyOrderWithSharesInDatabase() {
        assertThrows(DataIntegrityViolationException.class, () -> jdbc.update("insert into fund_orders (portfolio_id, "
                + "instrument_id, order_type, shares, fee_fixed, fee_percent, requested_at, valuation_date, status) "
                + "values (?, ?, 'BUY', 1, 0, 0, now(), current_date, 'PENDING')", Long.valueOf(portfolioId), fundId));
    }
}
