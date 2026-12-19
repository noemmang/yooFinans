package com.noemmang.yoofinans.portfolio.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

// Reglas de dinero y nombre de una cartera nueva: saldo igual al inicial, 2 decimales, rango y nombre normalizado
class PortfolioTest {

    private static Portfolio open(String name, String initialCash) {
        return Portfolio.open(1L, name, new BigDecimal(initialCash));
    }

    @Test
    void opensInEurosWithBalanceEqualToInitialCashAndTrimmedName() {
        Portfolio portfolio = open("  Mi cartera ", "10000");

        assertEquals("Mi cartera", portfolio.name());
        assertEquals("EUR", portfolio.currency());
        assertEquals(new BigDecimal("10000.00"), portfolio.initialCash());
        assertEquals(portfolio.initialCash(), portfolio.cashBalance());
        assertNull(portfolio.id());
        assertNull(portfolio.createdAt());
    }

    @Test
    void acceptsTheMinimumAndTheMaximumInitialCash() {
        assertEquals(new BigDecimal("0.01"), open("Mínima", "0.01").initialCash());
        assertEquals(new BigDecimal("10000000.00"), open("Máxima", "10000000").initialCash());
    }

    @Test
    void acceptsANameOf50Characters() {
        assertEquals(50, open("a".repeat(50), "100").name().length());
    }

    @Test
    void rejectsBlankName() {
        assertThrows(IllegalArgumentException.class, () -> open("   ", "100"));
    }

    @Test
    void rejectsNameLongerThan50Characters() {
        assertThrows(IllegalArgumentException.class, () -> open("a".repeat(51), "100"));
    }

    @Test
    void rejectsZeroAndNegativeInitialCash() {
        assertThrows(IllegalArgumentException.class, () -> open("Cartera", "0"));
        assertThrows(IllegalArgumentException.class, () -> open("Cartera", "-5.00"));
    }

    @Test
    void rejectsInitialCashAboveTheMaximum() {
        assertThrows(IllegalArgumentException.class, () -> open("Cartera", "10000000.01"));
    }

    @Test
    void rejectsMoreThanTwoDecimals() {
        assertThrows(IllegalArgumentException.class, () -> open("Cartera", "10.001"));
    }
}