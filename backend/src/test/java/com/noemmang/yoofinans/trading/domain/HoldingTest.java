package com.noemmang.yoofinans.trading.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

// Reglas de una posición: sumar y restar participaciones, no vender más de las que hay y quedar vacía al venderlas todas
class HoldingTest {

    private static Holding holding(String shares) {
        return new Holding(7L, 1L, 2L, new BigDecimal(shares));
    }

    @Test
    void opensWithoutIdAndWithTheGivenShares() {
        Holding holding = Holding.open(1L, 2L, new BigDecimal("5.500000"));

        assertNull(holding.id());
        assertEquals(new BigDecimal("5.500000"), holding.shares());
    }

    @Test
    void addIncreasesTheSharesAndKeepsTheId() {
        Holding holding = holding("5.000000").add(new BigDecimal("2.250000"));

        assertEquals(new BigDecimal("7.250000"), holding.shares());
        assertEquals(7L, holding.id());
    }

    @Test
    void removeDecreasesTheShares() {
        assertEquals(new BigDecimal("3.500000"), holding("5.000000").remove(new BigDecimal("1.500000")).shares());
    }

    @Test
    void removingEverythingLeavesItEmpty() {
        Holding remaining = holding("5.000000").remove(new BigDecimal("5.000000"));

        assertTrue(remaining.isEmpty());
        assertFalse(holding("5.000000").isEmpty());
    }

    @Test
    void removeRejectsMoreSharesThanHeld() {
        assertThrows(InsufficientSharesException.class, () -> holding("5.000000").remove(new BigDecimal("5.000001")));
    }

    @Test
    void takesAPercentageRoundingDownAndAllOfItAtOneHundred() {
        Holding holding = Holding.open(1L, 2L, new BigDecimal("1.000001"));

        assertEquals(new BigDecimal("0.500000"), holding.portion(new BigDecimal("50")));
        assertEquals(new BigDecimal("1.000001"), holding.portion(new BigDecimal("100")));
    }
}
