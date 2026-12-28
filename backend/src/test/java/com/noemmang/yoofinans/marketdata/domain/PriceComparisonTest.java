package com.noemmang.yoofinans.marketdata.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

// Periodo común, variación respecto a su primera sesión y precios sospechosos
class PriceComparisonTest {

    private static MarketPrice price(long id, int day, String close, ValidationStatus status) {
        return new MarketPrice(id, LocalDate.of(2026, 12, day), new BigDecimal(close), "EUR", "TEST", status);
    }

    private static MarketPrice price(long id, int day, String close) {
        return price(id, day, close, ValidationStatus.VALID);
    }

    private static PriceComparison compare(List<MarketPrice> first, List<MarketPrice> second) {
        Map<Long, List<MarketPrice>> prices = new LinkedHashMap<>();
        prices.put(1L, first);
        prices.put(2L, second);
        return PriceComparison.of(prices);
    }

    @Test
    void measuresEverySeriesFromTheFirstSharedSessionToTheLast() {
        PriceComparison result = compare(
                List.of(price(1, 1, "50"), price(1, 2, "100"), price(1, 3, "120"), price(1, 4, "110"), price(1, 7, "130")),
                List.of(price(2, 2, "200"), price(2, 4, "190")));

        assertEquals(LocalDate.of(2026, 12, 2), result.from());
        assertEquals(LocalDate.of(2026, 12, 4), result.to());
        assertEquals(new BigDecimal("10.00"), result.series().get(0).change());
        assertEquals(3, result.series().get(0).points().size());
        assertEquals(new BigDecimal("-5.00"), result.series().get(1).change());
        assertEquals(2, result.series().get(1).points().size());
    }

    @Test
    void ignoresSuspectPrices() {
        PriceComparison result = compare(
                List.of(price(1, 1, "100"), price(1, 2, "101"), price(1, 3, "900", ValidationStatus.SUSPECT)),
                List.of(price(2, 1, "10"), price(2, 2, "11"), price(2, 3, "12")));

        assertEquals(LocalDate.of(2026, 12, 2), result.to());
    }

    @Test
    void returnsNoPeriodWhenTheyShareFewerThanTwoSessions() {
        PriceComparison result = compare(List.of(price(1, 1, "100")), List.of(price(2, 1, "10")));

        assertNull(result.from());
        assertNull(result.series().get(0).change());
        assertEquals(List.of(), result.series().get(1).points());
    }
}
