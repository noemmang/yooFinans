package com.noemmang.yoofinans.trading.adapter.out;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.noemmang.yoofinans.IntegrationTest;
import com.noemmang.yoofinans.instruments.application.InstrumentRepository;
import com.noemmang.yoofinans.portfolio.application.PortfolioRepository;
import com.noemmang.yoofinans.portfolio.domain.FeeSchedule;
import com.noemmang.yoofinans.portfolio.domain.Portfolio;
import com.noemmang.yoofinans.trading.application.HoldingRepository;
import com.noemmang.yoofinans.trading.application.TransactionRepository;
import com.noemmang.yoofinans.trading.domain.Holding;
import com.noemmang.yoofinans.trading.domain.Transaction;
import com.noemmang.yoofinans.trading.domain.TransactionType;
import com.noemmang.yoofinans.trading.domain.TransactionPage;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

// Persistencia de operaciones y posiciones contra PostgreSQL real: lectura y orden, borrado en cascada y restricciones de las tablas
@IntegrationTest
@Transactional
class TradingRepositoryIntegrationTest {

    private static final LocalDate DAY_1 = LocalDate.of(2026, 12, 1);
    private static final LocalDate DAY_2 = LocalDate.of(2026, 12, 2);
    private static final LocalDate DAY_3 = LocalDate.of(2026, 12, 3);

    private static final String INSERT_TRANSACTION = "insert into transactions (portfolio_id, instrument_id, transaction_type, "
            + "execution_date, price, price_source, shares, gross_amount, fee, currency) values (?, ?, ?, ?, ?, 'TEST', ?, ?, ?, ?)";

    @Autowired TransactionRepository transactionRepository;
    @Autowired HoldingRepository holdingRepository;
    @Autowired PortfolioRepository portfolioRepository;
    @Autowired InstrumentRepository instrumentRepository;
    @Autowired JdbcTemplate jdbcTemplate;

    private Long portfolioId;
    private Long instrumentId;

    // Crea un usuario y una cartera nuevos y usa el primer instrumento del catálogo
    @BeforeEach
    void setUp() {
        Long userId = jdbcTemplate.queryForObject("insert into users (email, password_hash) values (?, 'HASHED') returning id",
                Long.class, "user-" + UUID.randomUUID() + "@example.com");
        portfolioId = portfolioRepository.save(Portfolio.open(userId, "Mi cartera")).id();
        instrumentId = instrumentRepository.findAll().get(0).getId();
    }

    private Transaction buyOn(LocalDate date, String amount) {
        return Transaction.buy(portfolioId, instrumentId, date, new BigDecimal("100.000000"), "TEST", "EUR",
                new BigDecimal(amount), FeeSchedule.NONE);
    }

    private int insertRaw(Long portfolio, Long instrument, String type, String price, String shares, String gross,
                          String fee, String currency) {
        return jdbcTemplate.update(INSERT_TRANSACTION, portfolio, instrument, type, DAY_1, new BigDecimal(price),
                new BigDecimal(shares), new BigDecimal(gross), new BigDecimal(fee), currency);
    }

    private int validInsert() {
        return insertRaw(portfolioId, instrumentId, "BUY", "100", "1", "100", "0", "EUR");
    }

    private int countRows(String table) {
        return jdbcTemplate.queryForObject("select count(*) from " + table + " where portfolio_id = ?", Integer.class, portfolioId);
    }

    @Test
    void savesATransactionAndReadsItBack() {
        Transaction saved = transactionRepository.save(buyOn(DAY_1, "1000"));

        assertNotNull(saved.id());
        assertNotNull(saved.requestedAt());
        assertEquals(new BigDecimal("10.000000"), saved.shares());
        assertEquals(new BigDecimal("1000.00"), saved.grossAmount());
        assertEquals(List.of(saved), transactionRepository.findAllByPortfolioId(portfolioId));
    }

    @Test
    void listsTransactionsNewestFirstAndBreaksTiesByCreationOrder() {
        Transaction first = transactionRepository.save(buyOn(DAY_1, "100"));
        Transaction third = transactionRepository.save(buyOn(DAY_3, "300"));
        Transaction secondOfDay3 = transactionRepository.save(buyOn(DAY_3, "350"));
        Transaction second = transactionRepository.save(buyOn(DAY_2, "200"));

        assertEquals(List.of(secondOfDay3, third, second, first), transactionRepository.findAllByPortfolioId(portfolioId));
    }

    @Test
    void doesNotListTheTransactionsOfAnotherPortfolio() {
        transactionRepository.save(buyOn(DAY_1, "100"));
        Long otherUser = jdbcTemplate.queryForObject("insert into users (email, password_hash) values (?, 'HASHED') returning id",
                Long.class, "user-" + UUID.randomUUID() + "@example.com");
        Long otherPortfolio = portfolioRepository.save(Portfolio.open(otherUser, "Otra")).id();

        assertTrue(transactionRepository.findAllByPortfolioId(otherPortfolio).isEmpty());
    }

    @Test
    void pagesTheHistoryNewestFirstWithItsTotals() {
        Transaction first = transactionRepository.save(buyOn(DAY_1, "100"));
        Transaction second = transactionRepository.save(buyOn(DAY_2, "200"));
        Transaction third = transactionRepository.save(buyOn(DAY_3, "300"));

        TransactionPage newest = transactionRepository.findPage(portfolioId, null, null, 0, 2);
        TransactionPage oldest = transactionRepository.findPage(portfolioId, null, null, 1, 2);

        assertEquals(List.of(third, second), newest.items());
        assertEquals(List.of(first), oldest.items());
        assertEquals(2, newest.totalPages());
        assertEquals(3, newest.totalItems());
    }

    @Test
    void filtersTheHistoryByTypeAndInstrument() {
        Transaction saved = transactionRepository.save(buyOn(DAY_1, "100"));

        assertEquals(List.of(saved),
                transactionRepository.findPage(portfolioId, TransactionType.BUY, instrumentId, 0, 10).items());
        assertTrue(transactionRepository.findPage(portfolioId, TransactionType.SELL, null, 0, 10).items().isEmpty());
        assertTrue(transactionRepository.findPage(portfolioId, null, instrumentId + 1_000, 0, 10).items().isEmpty());
    }

    @Test
    void findsTheDateOfTheLastTransaction() {
        assertTrue(transactionRepository.findLastExecutionDate(portfolioId, instrumentId).isEmpty());

        transactionRepository.save(buyOn(DAY_2, "100"));
        transactionRepository.save(buyOn(DAY_3, "100"));

        assertEquals(DAY_3, transactionRepository.findLastExecutionDate(portfolioId, instrumentId).orElseThrow());
    }

    @Test
    void savesUpdatesAndDeletesAHolding() {
        Holding saved = holdingRepository.save(Holding.open(portfolioId, instrumentId, new BigDecimal("5.250000")));
        assertNotNull(saved.id());
        assertEquals(saved, holdingRepository.findByPortfolioIdAndInstrumentId(portfolioId, instrumentId).orElseThrow());

        Holding updated = holdingRepository.save(saved.add(new BigDecimal("1.000000")));
        assertEquals(saved.id(), updated.id());
        assertEquals(new BigDecimal("6.250000"), updated.shares());
        assertEquals(1, countRows("holdings"));

        holdingRepository.delete(saved.id());
        assertTrue(holdingRepository.findByPortfolioIdAndInstrumentId(portfolioId, instrumentId).isEmpty());
    }

    @Test
    void listsTheHoldingsOfAPortfolio() {
        Holding saved = holdingRepository.save(Holding.open(portfolioId, instrumentId, new BigDecimal("2.000000")));

        assertEquals(List.of(saved), holdingRepository.findAllByPortfolioId(portfolioId));
    }

    @Test
    void deletesTheTransactionsAndHoldingsOfADeletedPortfolio() {
        transactionRepository.save(buyOn(DAY_1, "100"));
        holdingRepository.save(Holding.open(portfolioId, instrumentId, new BigDecimal("1.000000")));

        jdbcTemplate.update("delete from portfolios where id = ?", portfolioId);

        assertEquals(0, countRows("transactions"));
        assertEquals(0, countRows("holdings"));
    }

    @Test
    void acceptsAValidTransactionInserted() {
        assertEquals(1, validInsert());
    }

    @Test
    void rejectsAnUnknownTypeInDatabase() {
        assertThrows(DataIntegrityViolationException.class,
                () -> insertRaw(portfolioId, instrumentId, "HOLD", "100", "1", "100", "0", "EUR"));
    }

    @Test
    void rejectsNonPositivePriceInDatabase() {
        assertThrows(DataIntegrityViolationException.class,
                () -> insertRaw(portfolioId, instrumentId, "BUY", "0", "1", "100", "0", "EUR"));
    }

    @Test
    void rejectsNonPositiveSharesInDatabase() {
        assertThrows(DataIntegrityViolationException.class,
                () -> insertRaw(portfolioId, instrumentId, "BUY", "100", "0", "100", "0", "EUR"));
    }

    @Test
    void rejectsNonPositiveGrossAmountInDatabase() {
        assertThrows(DataIntegrityViolationException.class,
                () -> insertRaw(portfolioId, instrumentId, "BUY", "100", "1", "0", "0", "EUR"));
    }

    @Test
    void rejectsNegativeFeeInDatabase() {
        assertThrows(DataIntegrityViolationException.class,
                () -> insertRaw(portfolioId, instrumentId, "BUY", "100", "1", "100", "-0.01", "EUR"));
    }

    @Test
    void rejectsCurrencyWithWrongFormatInDatabase() {
        assertThrows(DataIntegrityViolationException.class,
                () -> insertRaw(portfolioId, instrumentId, "BUY", "100", "1", "100", "0", "eur"));
    }

    @Test
    void rejectsATransactionOfAnUnknownPortfolioInDatabase() {
        assertThrows(DataIntegrityViolationException.class,
                () -> insertRaw(-1L, instrumentId, "BUY", "100", "1", "100", "0", "EUR"));
    }

    @Test
    void rejectsATransactionOfAnUnknownInstrumentInDatabase() {
        assertThrows(DataIntegrityViolationException.class,
                () -> insertRaw(portfolioId, -1L, "BUY", "100", "1", "100", "0", "EUR"));
    }

    @Test
    void rejectsAHoldingWithZeroSharesInDatabase() {
        assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update(
                "insert into holdings (portfolio_id, instrument_id, shares) values (?, ?, 0)", portfolioId, instrumentId));
    }

    @Test
    void rejectsASecondHoldingOfTheSameInstrumentInDatabase() {
        jdbcTemplate.update("insert into holdings (portfolio_id, instrument_id, shares) values (?, ?, 1)", portfolioId, instrumentId);

        assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update(
                "insert into holdings (portfolio_id, instrument_id, shares) values (?, ?, 2)", portfolioId, instrumentId));
    }

    @Test
    void rejectsAHoldingOfAnUnknownPortfolioInDatabase() {
        assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update(
                "insert into holdings (portfolio_id, instrument_id, shares) values (-1, ?, 1)", instrumentId));
    }

    @Test
    void findsTheOwnersOfAnInstrumentWithoutRepeatingThem() {
        Long userId = jdbcTemplate.queryForObject("select user_id from portfolios where id = ?", Long.class,
                portfolioId);
        Long secondPortfolioId = portfolioRepository.save(Portfolio.open(userId, "Otra cartera")).id();
        holdingRepository.save(Holding.open(portfolioId, instrumentId, BigDecimal.ONE));
        holdingRepository.save(Holding.open(secondPortfolioId, instrumentId, BigDecimal.ONE));

        List<Long> owners = holdingRepository.findUserIdsByInstrumentId(instrumentId);

        assertEquals(1, owners.stream().filter(userId::equals).count());
    }
}
