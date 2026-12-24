package com.noemmang.yoofinans.investmentplans.adapter.in;

import com.noemmang.yoofinans.ApiTestClient;
import com.noemmang.yoofinans.IntegrationTest;
import com.noemmang.yoofinans.investmentplans.application.PlanService;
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

// Planes periódicos contra el servidor real: compras pasadas, aviso del Job, rechazo sin precios y acceso por usuario
@IntegrationTest
class PlanApiIntegrationTest {

    @LocalServerPort int port;
    @Autowired JdbcTemplate jdbcTemplate;
    @Autowired PlanService planService;

    private ApiTestClient api;
    private Long instrumentId;

    // Instrumento propio con un cierre al mes
    @BeforeEach
    void setUp() {
        api = new ApiTestClient(port);
        String code = UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
        instrumentId = jdbcTemplate.queryForObject("insert into instruments (name, isin, ticker, instrument_type, "
                + "tracked_index, exchange_mic, currency, issuer) values ('Plan test', ?, ?, 'ETF', 'Test', 'XETR', 'EUR', 'Test') "
                + "returning id", Long.class, "IE" + code.substring(0, 9) + "1", code.substring(0, 6));
        for (String date : new String[] { "2025-01-02", "2025-02-03", "2025-03-03" }) {
            jdbcTemplate.update("insert into market_prices (instrument_id, price_date, close_price, currency, source, "
                    + "validation_status) values (?, ?::date, 100, 'EUR', 'TEST', 'VALID')", instrumentId, date);
        }
    }

    // La API confirma datos de verdad y la base es compartida: se borra el instrumento propio y todo lo que cuelga de él
    @AfterEach
    void deleteOwnData() {
        jdbcTemplate.update("delete from investment_plans where instrument_id = ?", instrumentId);
        jdbcTemplate.update("delete from holdings where instrument_id = ?", instrumentId);
        jdbcTemplate.update("delete from transactions where instrument_id = ?", instrumentId);
        jdbcTemplate.update("delete from market_prices where instrument_id = ?", instrumentId);
        jdbcTemplate.update("delete from instruments where id = ?", instrumentId);
    }

    private HttpResponse<String> create(String token, String portfolioId, String startDate) throws Exception {
        return api.send("POST", "/api/portfolios/" + portfolioId + "/plans", "{\"instrumentId\":" + instrumentId
                + ",\"amount\":200,\"frequency\":\"MONTHS\",\"every\":1,\"startDate\":\"" + startDate + "\"}", token);
    }

    private String createPortfolio(String token) throws Exception {
        return ApiTestClient.integerField(api.send("POST", "/api/portfolios",
                "{\"name\":\"Planes\",\"initialCash\":100}", token).body(), "id");
    }

    @Test
    void aPlanStartingInThePastBuysEveryPeriodThatHasAPrice() throws Exception {
        String token = api.registerAndLogin();
        String portfolioId = createPortfolio(token);

        HttpResponse<String> response = create(token, portfolioId, "2025-01-02");

        assertEquals(201, response.statusCode(), response.body());
        assertTrue(response.body().contains("\"nextDate\":\"2025-04-02\""), response.body());
        String history = api.send("GET", "/api/portfolios/" + portfolioId + "/transactions", null, token).body();
        assertTrue(history.contains("\"totalItems\":3"), history);
        String holdings = api.send("GET", "/api/portfolios/" + portfolioId + "/holdings", null, token).body();
        assertTrue(holdings.contains("\"shares\":6.000000"), holdings);
    }

    @Test
    void theJobNotifiesThePurchasesItMakes() throws Exception {
        String token = api.registerAndLogin();
        String portfolioId = createPortfolio(token);
        String planId = ApiTestClient.integerField(create(token, portfolioId, "2025-01-02").body(), "id");

        jdbcTemplate.update("insert into market_prices (instrument_id, price_date, close_price, currency, source, "
                + "validation_status) values (?, '2025-04-02', 100, 'EUR', 'TEST', 'VALID')", instrumentId);
        planService.run(Long.valueOf(portfolioId), Long.valueOf(planId));

        String inbox = api.send("GET", "/api/notifications", null, token).body();
        assertTrue(inbox.contains("\"type\":\"PLAN_EXECUTED\""), inbox);
        assertTrue(inbox.contains("\"purchases\":1"), inbox);
    }

    @Test
    void rejectsAStartBeforeTheFirstStoredPriceWithoutCreatingAnything() throws Exception {
        String token = api.registerAndLogin();
        String portfolioId = createPortfolio(token);

        HttpResponse<String> response = create(token, portfolioId, "2024-12-01");

        assertEquals(409, response.statusCode());
        assertTrue(response.body().contains("START_DATE_WITHOUT_PRICES"), response.body());
        assertEquals("[]", api.send("GET", "/api/portfolios/" + portfolioId + "/plans", null, token).body());
    }

    @Test
    void onlyTheOwnerCanSeeOrCreatePlans() throws Exception {
        String owner = api.registerAndLogin();
        String portfolioId = createPortfolio(owner);
        String other = api.registerAndLogin();

        assertEquals(404, create(other, portfolioId, "2025-01-02").statusCode());
        assertEquals(404, api.send("GET", "/api/portfolios/" + portfolioId + "/plans", null, other).statusCode());
    }
}
