package com.noemmang.yoofinans.marketdata.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

// Variaciones a un día, un mes y tres meses: redondeo, huecos y precios sospechosos
class PriceTrendTest {

    private static MarketPrice price(String date, String close, ValidationStatus status) {
        return new MarketPrice(1L, LocalDate.parse(date), new BigDecimal(close), "EUR", "TEST", status);
    }

    private static MarketPrice price(String date, String close) {
        return price(date, close, ValidationStatus.VALID);
    }

    @Test
    void computesEachChangeAgainstItsReference() {
        PriceTrend trend = PriceTrend.of(List.of(price("2026-09-23", "80"), price("2026-11-23", "90"),
                price("2026-12-22", "97"), price("2026-12-23", "99"))).orElseThrow();

        assertEquals(new BigDecimal("2.06"), trend.dayChange());
        assertEquals(new BigDecimal("10.00"), trend.monthChange());
        assertEquals(new BigDecimal("23.75"), trend.quarterChange());
    }

    @Test
    void leavesChangeEmptyWhenHistoryIsTooShortOrHasAGap() {
        PriceTrend trend = PriceTrend.of(List.of(price("2026-12-01", "100"), price("2026-12-23", "90"))).orElseThrow();

        assertNull(trend.dayChange());
        assertNull(trend.monthChange());
        assertNull(trend.quarterChange());
    }

    @Test
    void ignoresSuspectPrices() {
        PriceTrend trend = PriceTrend.of(List.of(price("2026-12-21", "100"), price("2026-12-22", "95"),
                price("2026-12-23", "500", ValidationStatus.SUSPECT))).orElseThrow();

        assertEquals(LocalDate.parse("2026-12-22"), trend.date());
        assertEquals(new BigDecimal("-5.00"), trend.dayChange());
    }

    @Test
    void isEmptyWithoutValidPrices() {
        assertTrue(PriceTrend.of(List.of()).isEmpty());
        assertTrue(PriceTrend.of(List.of(price("2026-12-23", "1", ValidationStatus.SUSPECT))).isEmpty());
    }
}
