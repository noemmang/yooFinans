package com.noemmang.yoofinans.portfolio.adapter.out;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.noemmang.yoofinans.IntegrationTest;
import com.noemmang.yoofinans.portfolio.application.PortfolioRepository;
import com.noemmang.yoofinans.portfolio.domain.FeeSchedule;
import com.noemmang.yoofinans.portfolio.domain.Portfolio;
import com.noemmang.yoofinans.portfolio.domain.PortfolioNameAlreadyUsedException;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

// Persistencia de carteras contra PostgreSQL real: lectura por usuario, nombre único, bloqueo, saldo, comisiones y restricciones de la tabla (una por test)
@IntegrationTest
@Transactional
class PortfolioRepositoryIntegrationTest {

    private static final String INSERT_PORTFOLIO =
            "insert into portfolios (user_id, name, currency, initial_cash, cash_balance) values (?, ?, ?, ?, ?)";

    @Autowired PortfolioRepository portfolioRepository;
    @Autowired JdbcTemplate jdbcTemplate;

    // Crea un usuario con correo único directamente en la tabla y devuelve su id
    private Long newUserId() {
        return jdbcTemplate.queryForObject("insert into users (email, password_hash) values (?, 'HASHED') returning id",
                Long.class, "user-" + UUID.randomUUID() + "@example.com");
    }

    private Portfolio savePortfolio(Long userId, String name) {
        return portfolioRepository.save(Portfolio.open(userId, name, new BigDecimal("1000")));
    }

    private int insertRaw(Long userId, String name, String currency, String initialCash, String cashBalance) {
        return jdbcTemplate.update(INSERT_PORTFOLIO, userId, name, currency, new BigDecimal(initialCash),
                new BigDecimal(cashBalance));
    }

    @Test
    void savesAPortfolioAndReadsItBack() {
        Long userId = newUserId();

        Portfolio saved = savePortfolio(userId, "Mi cartera");

        assertNotNull(saved.id());
        assertNotNull(saved.createdAt());
        assertEquals("EUR", saved.currency());
        assertEquals(saved, portfolioRepository.findByIdAndUserId(saved.id(), userId).orElseThrow());
    }

    @Test
    void doesNotReturnThePortfolioOfAnotherUser() {
        Long owner = newUserId();
        Long other = newUserId();
        Portfolio saved = savePortfolio(owner, "Mi cartera");

        assertTrue(portfolioRepository.findByIdAndUserId(saved.id(), other).isEmpty());
        assertTrue(portfolioRepository.findAllByUserId(other).isEmpty());
        assertEquals(0, portfolioRepository.countByUserId(other));
    }

    @Test
    void listsThePortfoliosOfAUserFromOldestToNewestAndCountsThem() {
        Long userId = newUserId();
        Portfolio first = savePortfolio(userId, "Primera");
        Portfolio second = savePortfolio(userId, "Segunda");

        assertEquals(List.of(first, second), portfolioRepository.findAllByUserId(userId));
        assertEquals(2, portfolioRepository.countByUserId(userId));
    }

    @Test
    void detectsAnExistingNameIgnoringCaseOnlyForTheSameUser() {
        Long owner = newUserId();
        Long other = newUserId();
        savePortfolio(owner, "Mi cartera");

        assertTrue(portfolioRepository.existsByUserIdAndName(owner, "MI CARTERA"));
        assertFalse(portfolioRepository.existsByUserIdAndName(other, "Mi cartera"));
    }

    @Test
    void translatesADuplicateNameIgnoringCaseIntoADomainException() {
        Long userId = newUserId();
        savePortfolio(userId, "Mi cartera");

        assertThrows(PortfolioNameAlreadyUsedException.class, () -> savePortfolio(userId, "MI CARTERA"));
    }

    @Test
    void allowsTheSameNameForDifferentUsers() {
        savePortfolio(newUserId(), "Mi cartera");

        assertNotNull(savePortfolio(newUserId(), "Mi cartera").id());
    }

    @Test
    void rejectsDuplicateNameIgnoringCaseInDatabase() {
        Long userId = newUserId();
        insertRaw(userId, "Mi cartera", "EUR", "100", "100");

        assertThrows(DataIntegrityViolationException.class, () -> insertRaw(userId, "MI CARTERA", "EUR", "100", "100"));
    }

    @Test
    void rejectsZeroInitialCashInDatabase() {
        Long userId = newUserId();

        assertThrows(DataIntegrityViolationException.class, () -> insertRaw(userId, "Cartera", "EUR", "0", "0"));
    }

    @Test
    void rejectsInitialCashAboveTheMaximumInDatabase() {
        Long userId = newUserId();

        assertThrows(DataIntegrityViolationException.class,
                () -> insertRaw(userId, "Cartera", "EUR", "10000000.01", "100"));
    }

    @Test
    void rejectsNegativeCashBalanceInDatabase() {
        Long userId = newUserId();

        assertThrows(DataIntegrityViolationException.class, () -> insertRaw(userId, "Cartera", "EUR", "100", "-0.01"));
    }

    @Test
    void rejectsBlankNameInDatabase() {
        Long userId = newUserId();

        assertThrows(DataIntegrityViolationException.class, () -> insertRaw(userId, "", "EUR", "100", "100"));
    }

    @Test
    void rejectsNameWithSurroundingSpacesInDatabase() {
        Long userId = newUserId();

        assertThrows(DataIntegrityViolationException.class, () -> insertRaw(userId, " Cartera ", "EUR", "100", "100"));
    }

    @Test
    void rejectsCurrencyWithWrongFormatInDatabase() {
        Long userId = newUserId();

        assertThrows(DataIntegrityViolationException.class, () -> insertRaw(userId, "Cartera", "eur", "100", "100"));
    }

    @Test
    void rejectsPortfolioOfAnUnknownUserInDatabase() {
        assertThrows(DataIntegrityViolationException.class, () -> insertRaw(-1L, "Cartera", "EUR", "100", "100"));
    }

    @Test
    void deletesThePortfoliosOfADeletedUser() {
        Long userId = newUserId();
        insertRaw(userId, "Cartera", "EUR", "100", "100");

        jdbcTemplate.update("delete from users where id = ?", userId);

        Integer remaining = jdbcTemplate.queryForObject(
                "select count(*) from portfolios where user_id = ?", Integer.class, userId);
        assertEquals(0, remaining);
    }

    @Test
    void savesANewPortfolioWithoutFees() {
        Portfolio saved = savePortfolio(newUserId(), "Mi cartera");

        assertEquals(FeeSchedule.NONE, saved.fees());
    }

    @Test
    void updatesTheFeesAndReadsThemBack() {
        Long userId = newUserId();
        Portfolio saved = savePortfolio(userId, "Mi cartera");
        FeeSchedule fees = new FeeSchedule(new BigDecimal("1"), new BigDecimal("0.25"), new BigDecimal("2.5"), new BigDecimal("0.1"));

        portfolioRepository.updateFees(saved.id(), fees);

        assertEquals(fees, portfolioRepository.findByIdAndUserId(saved.id(), userId).orElseThrow().fees());
    }

    @Test
    void updatesTheCashBalanceWithoutTouchingTheInitialCash() {
        Long userId = newUserId();
        Portfolio saved = savePortfolio(userId, "Mi cartera");

        portfolioRepository.updateCashBalance(saved.id(), new BigDecimal("640.25"));

        Portfolio reloaded = portfolioRepository.findByIdAndUserId(saved.id(), userId).orElseThrow();
        assertEquals(new BigDecimal("640.25"), reloaded.cashBalance());
        assertEquals(new BigDecimal("1000.00"), reloaded.initialCash());
    }

    @Test
    void locksOnlyAPortfolioOfTheGivenUser() {
        Long owner = newUserId();
        Long other = newUserId();
        Portfolio saved = savePortfolio(owner, "Mi cartera");

        assertEquals(saved, portfolioRepository.findByIdAndUserIdForUpdate(saved.id(), owner).orElseThrow());
        assertTrue(portfolioRepository.findByIdAndUserIdForUpdate(saved.id(), other).isEmpty());
    }

    // Cada restricción va en su propio test: tras un error de la base, PostgreSQL deja abortada la transacción del test
    private void assertFeeRejected(String sql) {
        Long portfolioId = savePortfolio(newUserId(), "Mi cartera").id();

        assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update(sql, portfolioId));
    }

    @Test
    void rejectsABuyFixedFeeAboveTheMaximumInDatabase() {
        assertFeeRejected("update portfolios set buy_fee_fixed = 1000.01 where id = ?");
    }

    @Test
    void rejectsABuyPercentFeeAboveTheMaximumInDatabase() {
        assertFeeRejected("update portfolios set buy_fee_percent = 10.0001 where id = ?");
    }

    @Test
    void rejectsANegativeSellFixedFeeInDatabase() {
        assertFeeRejected("update portfolios set sell_fee_fixed = -0.01 where id = ?");
    }

    @Test
    void rejectsANegativeSellPercentFeeInDatabase() {
        assertFeeRejected("update portfolios set sell_fee_percent = -0.0001 where id = ?");
    }
}
