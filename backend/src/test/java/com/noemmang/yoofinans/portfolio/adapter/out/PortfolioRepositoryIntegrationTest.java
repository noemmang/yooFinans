package com.noemmang.yoofinans.portfolio.adapter.out;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.noemmang.yoofinans.IntegrationTest;
import com.noemmang.yoofinans.portfolio.application.PortfolioRepository;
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

// Persistencia de carteras contra PostgreSQL real: lectura por usuario, nombre único y restricciones de la tabla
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
}