package com.noemmang.yoofinans.trading.adapter.in;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.noemmang.yoofinans.ApiTestClient;
import com.noemmang.yoofinans.IntegrationTest;
import com.noemmang.yoofinans.instruments.application.InstrumentRepository;
import java.math.BigDecimal;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;

// API de compras y ventas contra el servidor real: precio de ejecución, saldo y posiciones, comisiones, rechazos con su código, acceso por usuario y operaciones simultáneas
@IntegrationTest
class TradingApiIntegrationTest {

    private static final String SOURCE = "TRADING_API_TEST";
    private static final LocalDate DAY_1 = LocalDate.of(2026, 12, 1);
    private static final LocalDate DAY_2 = LocalDate.of(2026, 12, 2);
    private static final LocalDate DAY_3 = LocalDate.of(2026, 12, 3);

    @Value("${local.server.port}") int port;
    @Autowired JdbcTemplate jdbcTemplate;
    @Autowired InstrumentRepository instrumentRepository;

    private ApiTestClient api;
    private Long instrumentId;

    // Deja tres precios válidos (100, 125 y 200) del primer instrumento del catálogo; la API no los escribe, así que van por SQL
    @BeforeEach
    void setUp() {
        api = new ApiTestClient(port);
        instrumentId = instrumentRepository.findAll().get(0).getId();
        insertPrice(DAY_1, "100.000000");
        insertPrice(DAY_2, "125.000000");
        insertPrice(DAY_3, "200.000000");
    }

    // Esta clase confirma datos de verdad (no es @Transactional): se borra lo que crea para no afectar a otros tests
    @AfterEach
    void cleanUp() {
        jdbcTemplate.update("delete from holdings where instrument_id = ?", instrumentId);
        jdbcTemplate.update("delete from transactions where instrument_id = ?", instrumentId);
        jdbcTemplate.update("delete from market_prices where source = ?", SOURCE);
    }

    private void insertPrice(LocalDate date, String close) {
        jdbcTemplate.update("insert into market_prices (instrument_id, price_date, close_price, currency, source, "
                + "validation_status) values (?, ?, ?, 'EUR', ?, 'VALID')", instrumentId, date, new BigDecimal(close), SOURCE);
    }

    private String createPortfolio(String token, String cash) throws Exception {
        HttpResponse<String> created = api.send("POST", "/api/portfolios",
                "{\"name\":\"Cartera " + System.nanoTime() + "\",\"initialCash\":" + cash + "}", token);
        assertEquals(201, created.statusCode());
        return ApiTestClient.integerField(created.body(), "id");
    }

    private HttpResponse<String> buy(String token, String portfolioId, String amount, LocalDate date) throws Exception {
        return api.send("POST", "/api/portfolios/" + portfolioId + "/transactions/buy", body(instrumentId, "amount", amount, date), token);
    }

    private HttpResponse<String> sell(String token, String portfolioId, String shares, LocalDate date) throws Exception {
        return api.send("POST", "/api/portfolios/" + portfolioId + "/transactions/sell", body(instrumentId, "shares", shares, date), token);
    }

    private static String body(Long instrument, String field, String value, LocalDate date) {
        return "{\"instrumentId\":" + instrument + ",\"" + field + "\":" + value
                + (date == null ? "" : ",\"tradeDate\":\"" + date + "\"") + "}";
    }

    private void setFees(String token, String portfolioId, String json) throws Exception {
        assertEquals(200, api.send("PUT", "/api/portfolios/" + portfolioId + "/fees", json, token).statusCode());
    }

    // Saldo actual de la cartera leído por la API
    private BigDecimal cashBalance(String token, String portfolioId) throws Exception {
        String body = api.send("GET", "/api/portfolios/" + portfolioId, null, token).body();
        Matcher matcher = Pattern.compile("\"cashBalance\":([0-9.]+)").matcher(body);
        assertTrue(matcher.find());
        return new BigDecimal(matcher.group(1));
    }

    private static void assertCode(HttpResponse<String> response, int status, String code) {
        assertEquals(status, response.statusCode());
        assertTrue(response.body().contains("\"code\":\"" + code + "\""), response.body());
    }

    @Test
    void buysAtTheLatestCloseAndUpdatesBalanceAndHoldings() throws Exception {
        String token = api.registerAndLogin();
        String portfolioId = createPortfolio(token, "10000");

        HttpResponse<String> response = buy(token, portfolioId, "1000", null);

        assertEquals(201, response.statusCode());
        assertTrue(response.body().contains("\"type\":\"BUY\""));
        assertTrue(response.body().contains("\"executionDate\":\"2026-12-03\""));
        assertTrue(response.body().contains("\"price\":200.000000"));
        assertTrue(response.body().contains("\"shares\":5.000000"));
        assertTrue(response.body().contains("\"grossAmount\":1000.00"));
        assertTrue(response.body().contains("\"fee\":0.00"));
        assertEquals(new BigDecimal("9000.00"), cashBalance(token, portfolioId));
        String holdings = api.send("GET", "/api/portfolios/" + portfolioId + "/holdings", null, token).body();
        assertTrue(holdings.contains("\"instrumentId\":" + instrumentId));
        assertTrue(holdings.contains("\"shares\":5.000000"));
    }

    @Test
    void buysAtTheCloseOfTheRequestedDate() throws Exception {
        String token = api.registerAndLogin();
        String portfolioId = createPortfolio(token, "10000");

        HttpResponse<String> response = buy(token, portfolioId, "1000", DAY_2);

        assertEquals(201, response.statusCode());
        assertTrue(response.body().contains("\"executionDate\":\"2026-12-02\""));
        assertTrue(response.body().contains("\"shares\":8.000000"));
    }

    @Test
    void chargesTheFeesConfiguredInThePortfolio() throws Exception {
        String token = api.registerAndLogin();
        String portfolioId = createPortfolio(token, "10000");
        setFees(token, portfolioId, "{\"buyFixed\":1,\"buyPercent\":0.25,\"sellFixed\":2,\"sellPercent\":0.5}");

        HttpResponse<String> response = buy(token, portfolioId, "1000", DAY_1);

        assertTrue(response.body().contains("\"fee\":3.50"));
        assertEquals(new BigDecimal("8996.50"), cashBalance(token, portfolioId));
    }

    @Test
    void aFeeChangeDoesNotAffectOperationsAlreadyDone() throws Exception {
        String token = api.registerAndLogin();
        String portfolioId = createPortfolio(token, "10000");
        buy(token, portfolioId, "1000", DAY_1);

        setFees(token, portfolioId, "{\"buyFixed\":50,\"buyPercent\":5,\"sellFixed\":50,\"sellPercent\":5}");

        String history = api.send("GET", "/api/portfolios/" + portfolioId + "/transactions", null, token).body();
        assertTrue(history.contains("\"fee\":0.00"));
        assertEquals(new BigDecimal("9000.00"), cashBalance(token, portfolioId));
    }

    @Test
    void sellsPartOfAPositionCreditingTheAmountMinusTheFee() throws Exception {
        String token = api.registerAndLogin();
        String portfolioId = createPortfolio(token, "10000");
        buy(token, portfolioId, "1000", DAY_1);
        setFees(token, portfolioId, "{\"buyFixed\":0,\"buyPercent\":0,\"sellFixed\":2,\"sellPercent\":0.5}");

        HttpResponse<String> response = sell(token, portfolioId, "4", DAY_3);

        assertEquals(201, response.statusCode());
        assertTrue(response.body().contains("\"type\":\"SELL\""));
        assertTrue(response.body().contains("\"grossAmount\":800.00"));
        assertTrue(response.body().contains("\"fee\":6.00"));
        assertEquals(new BigDecimal("9794.00"), cashBalance(token, portfolioId));
        assertTrue(api.send("GET", "/api/portfolios/" + portfolioId + "/holdings", null, token).body().contains("\"shares\":6.000000"));
    }

    @Test
    void sellingEverythingRemovesThePosition() throws Exception {
        String token = api.registerAndLogin();
        String portfolioId = createPortfolio(token, "10000");
        buy(token, portfolioId, "1000", DAY_1);

        assertEquals(201, sell(token, portfolioId, "10", DAY_2).statusCode());

        assertEquals("[]", api.send("GET", "/api/portfolios/" + portfolioId + "/holdings", null, token).body());
    }

    @Test
    void rejectsSellingMoreThanHeldOrWhatIsNotHeld() throws Exception {
        String token = api.registerAndLogin();
        String portfolioId = createPortfolio(token, "10000");

        assertCode(sell(token, portfolioId, "1", null), 409, "INSUFFICIENT_SHARES");
        buy(token, portfolioId, "1000", DAY_1);
        assertCode(sell(token, portfolioId, "10.000001", DAY_2), 409, "INSUFFICIENT_SHARES");
    }

    @Test
    void rejectsABuyWithoutEnoughBalanceAndLeavesEverythingUnchanged() throws Exception {
        String token = api.registerAndLogin();
        String portfolioId = createPortfolio(token, "1000");

        assertCode(buy(token, portfolioId, "1000.01", null), 409, "INSUFFICIENT_BALANCE");

        assertEquals(new BigDecimal("1000.00"), cashBalance(token, portfolioId));
        assertTrue(api.send("GET", "/api/portfolios/" + portfolioId + "/transactions", null, token).body()
                .contains("\"totalItems\":0"));
        assertEquals("[]", api.send("GET", "/api/portfolios/" + portfolioId + "/holdings", null, token).body());
    }

    @Test
    void rejectsADateWithoutPrice() throws Exception {
        String token = api.registerAndLogin();
        String portfolioId = createPortfolio(token, "1000");

        assertCode(buy(token, portfolioId, "100", LocalDate.of(2026, 11, 30)), 409, "NO_PRICE_AVAILABLE");
        assertCode(buy(token, portfolioId, "100", LocalDate.of(2999, 1, 1)), 409, "NO_PRICE_AVAILABLE");
    }

    @Test
    void rejectsASuspectPrice() throws Exception {
        String token = api.registerAndLogin();
        String portfolioId = createPortfolio(token, "1000");
        jdbcTemplate.update("update market_prices set validation_status = 'SUSPECT' where source = ? and price_date = ?", SOURCE, DAY_2);

        assertCode(buy(token, portfolioId, "100", DAY_2), 409, "PRICE_NOT_RELIABLE");
    }

    @Test
    void rejectsADateBeforeTheLastTradeOfThePortfolio() throws Exception {
        String token = api.registerAndLogin();
        String portfolioId = createPortfolio(token, "1000");
        buy(token, portfolioId, "100", DAY_3);

        assertCode(buy(token, portfolioId, "100", DAY_1), 409, "TRADE_DATE_BEFORE_LAST_TRADE");
        assertEquals(201, buy(token, portfolioId, "100", DAY_3).statusCode());
    }

    @Test
    void reportsAnUnknownInstrument() throws Exception {
        String token = api.registerAndLogin();
        String portfolioId = createPortfolio(token, "1000");

        HttpResponse<String> response = api.send("POST", "/api/portfolios/" + portfolioId + "/transactions/buy",
                body(999999L, "amount", "100", null), token);

        assertCode(response, 404, "INSTRUMENT_NOT_FOUND");
    }

    @Test
    void anotherUserCannotOperateOrReadAPortfolio() throws Exception {
        String owner = api.registerAndLogin();
        String other = api.registerAndLogin();
        String portfolioId = createPortfolio(owner, "1000");

        assertCode(buy(other, portfolioId, "100", null), 404, "PORTFOLIO_NOT_FOUND");
        assertCode(sell(other, portfolioId, "1", null), 404, "PORTFOLIO_NOT_FOUND");
        assertCode(api.send("GET", "/api/portfolios/" + portfolioId + "/transactions", null, other), 404, "PORTFOLIO_NOT_FOUND");
        assertCode(api.send("GET", "/api/portfolios/" + portfolioId + "/holdings", null, other), 404, "PORTFOLIO_NOT_FOUND");
        assertEquals(new BigDecimal("1000.00"), cashBalance(owner, portfolioId));
    }

    @Test
    void validatesTheRequestBody() throws Exception {
        String token = api.registerAndLogin();
        String portfolioId = createPortfolio(token, "1000");

        assertCode(buy(token, portfolioId, "0", null), 400, "VALIDATION_ERROR");
        assertCode(buy(token, portfolioId, "-5", null), 400, "VALIDATION_ERROR");
        assertCode(buy(token, portfolioId, "10.001", null), 400, "VALIDATION_ERROR");
        assertCode(sell(token, portfolioId, "0", null), 400, "VALIDATION_ERROR");
        assertCode(sell(token, portfolioId, "0.0000001", null), 400, "VALIDATION_ERROR");
        assertCode(api.send("POST", "/api/portfolios/" + portfolioId + "/transactions/buy", "{\"amount\":100}", token),
                400, "VALIDATION_ERROR");
        assertCode(api.send("POST", "/api/portfolios/" + portfolioId + "/transactions/buy",
                "{\"instrumentId\":" + instrumentId + ",\"amount\":100,\"tradeDate\":\"not-a-date\"}", token), 400, "INVALID_REQUEST");
    }

    @Test
    void requiresAuthentication() throws Exception {
        assertCode(api.send("POST", "/api/portfolios/1/transactions/buy", "{\"instrumentId\":1,\"amount\":100}", null), 401, "UNAUTHORIZED");
        assertCode(api.send("GET", "/api/portfolios/1/transactions", null, null), 401, "UNAUTHORIZED");
        assertCode(api.send("GET", "/api/portfolios/1/holdings", null, null), 401, "UNAUTHORIZED");
    }

    @Test
    void filtersTheHistoryByTypeAndRejectsAnUnknownOne() throws Exception {
        String token = api.registerAndLogin();
        String portfolioId = createPortfolio(token, "10000");
        buy(token, portfolioId, "100", DAY_1);
        String path = "/api/portfolios/" + portfolioId + "/transactions";

        assertTrue(api.send("GET", path + "?type=SELL", null, token).body().contains("\"totalItems\":0"));
        assertTrue(api.send("GET", path + "?type=BUY&page=0", null, token).body().contains("\"totalItems\":1"));
        assertCode(api.send("GET", path + "?type=HOLD", null, token), 400, "INVALID_REQUEST");
    }

    @Test
    void listsTheHistoryNewestFirst() throws Exception {
        String token = api.registerAndLogin();
        String portfolioId = createPortfolio(token, "10000");
        buy(token, portfolioId, "100", DAY_1);
        buy(token, portfolioId, "100", DAY_2);

        String history = api.send("GET", "/api/portfolios/" + portfolioId + "/transactions", null, token).body();

        assertTrue(history.indexOf("2026-12-02") >= 0);
        assertTrue(history.indexOf("2026-12-02") < history.indexOf("2026-12-01"));
    }

    @Test
    void theBalanceAndThePositionsAlwaysMatchTheHistory() throws Exception {
        String token = api.registerAndLogin();
        String portfolioId = createPortfolio(token, "10000");
        setFees(token, portfolioId, "{\"buyFixed\":1,\"buyPercent\":0.25,\"sellFixed\":2,\"sellPercent\":0.5}");
        buy(token, portfolioId, "1234.56", DAY_1);
        buy(token, portfolioId, "777.77", DAY_2);
        sell(token, portfolioId, "3.333333", DAY_3);
        buy(token, portfolioId, "50", DAY_3);

        BigDecimal cashFromHistory = jdbcTemplate.queryForObject("select p.initial_cash + coalesce(sum(case when t.transaction_type = 'SELL' "
                + "then t.gross_amount - t.fee else -(t.gross_amount + t.fee) end), 0) from portfolios p "
                + "left join transactions t on t.portfolio_id = p.id where p.id = ? group by p.id", BigDecimal.class, Long.valueOf(portfolioId));
        BigDecimal sharesFromHistory = jdbcTemplate.queryForObject("select coalesce(sum(case when transaction_type = 'BUY' then shares "
                + "else -shares end), 0) from transactions where portfolio_id = ?", BigDecimal.class, Long.valueOf(portfolioId));
        BigDecimal heldShares = jdbcTemplate.queryForObject("select coalesce(sum(shares), 0) from holdings where portfolio_id = ?",
                BigDecimal.class, Long.valueOf(portfolioId));

        assertEquals(0, cashFromHistory.compareTo(cashBalance(token, portfolioId)));
        assertEquals(0, sharesFromHistory.compareTo(heldShares));
    }

    // Seis compras simultáneas de 300 con 1.000 de saldo: gracias al bloqueo de la fila de la cartera solo caben tres, sin saldo negativo
    @Test
    void simultaneousBuysNeverSpendMoreThanTheBalance() throws Exception {
        String token = api.registerAndLogin();
        String portfolioId = createPortfolio(token, "1000");
        int requests = 6;
        ExecutorService executor = Executors.newFixedThreadPool(requests);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Integer>> results = new ArrayList<>();
        try {
            for (int i = 0; i < requests; i++) {
                results.add(executor.submit(() -> {
                    start.await();
                    return buy(token, portfolioId, "300", DAY_3).statusCode();
                }));
            }
            start.countDown();
            int created = 0;
            int rejected = 0;
            for (Future<Integer> result : results) {
                int status = result.get();
                if (status == 201) {
                    created++;
                } else if (status == 409) {
                    rejected++;
                }
            }
            assertEquals(3, created);
            assertEquals(3, rejected);
        } finally {
            executor.shutdownNow();
        }

        assertEquals(new BigDecimal("100.00"), cashBalance(token, portfolioId));
        assertTrue(api.send("GET", "/api/portfolios/" + portfolioId + "/holdings", null, token).body().contains("\"shares\":4.500000"));
    }
}
