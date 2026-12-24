package com.noemmang.yoofinans.portfolio.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

// Reglas de una cartera nueva: nombre normalizado y sin comisiones
class PortfolioTest {

    private static Portfolio open(String name) {
        return Portfolio.open(1L, name);
    }

    @Test
    void opensInEurosWithTrimmedName() {
        Portfolio portfolio = open("  Mi cartera ");

        assertEquals("Mi cartera", portfolio.name());
        assertEquals("EUR", portfolio.currency());
        assertNull(portfolio.id());
        assertNull(portfolio.createdAt());
    }

    @Test
    void acceptsANameOf50Characters() {
        assertEquals(50, open("a".repeat(50)).name().length());
    }

    @Test
    void rejectsBlankName() {
        assertThrows(IllegalArgumentException.class, () -> open("   "));
    }

    @Test
    void rejectsNameLongerThan50Characters() {
        assertThrows(IllegalArgumentException.class, () -> open("a".repeat(51)));
    }

    @Test
    void opensWithoutFees() {
        assertEquals(FeeSchedule.NONE, open("Cartera").fees());
    }

    @Test
    void withFeesReplacesOnlyTheFees() {
        FeeSchedule fees = new FeeSchedule(new BigDecimal("1"), new BigDecimal("0.25"), new BigDecimal("1"), BigDecimal.ZERO);
        Portfolio portfolio = open("Cartera");

        Portfolio changed = portfolio.withFees(fees);

        assertEquals(fees, changed.fees());
        assertEquals(portfolio.name(), changed.name());
    }
}
