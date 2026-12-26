package com.noemmang.yoofinans.trading.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.noemmang.yoofinans.portfolio.domain.FeeSchedule;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;

// Fecha de valoración según la hora límite (con fin de semana y horario de verano) y hasta cuándo se puede anular
class FundOrderTest {

    private static final LocalTime CUTOFF = LocalTime.of(11, 0);

    private static LocalDate valuation(String instant) {
        return FundOrder.valuationDate(Instant.parse(instant), CUTOFF);
    }

    @Test
    void usesTheSameDayBeforeTheCutoff() {
        assertEquals(LocalDate.of(2026, 12, 3), valuation("2026-12-03T10:59:59Z"));
    }

    @Test
    void usesTheNextDayFromTheCutoff() {
        assertEquals(LocalDate.of(2026, 12, 4), valuation("2026-12-03T11:00:00Z"));
    }

    @Test
    void movesWeekendsToMonday() {
        assertEquals(LocalDate.of(2026, 12, 7), valuation("2026-12-04T12:00:00Z"));
        assertEquals(LocalDate.of(2026, 12, 7), valuation("2026-12-05T09:00:00Z"));
    }

    @Test
    void readsTheCutoffInIrishSummerTime() {
        assertEquals(LocalDate.of(2026, 7, 2), valuation("2026-07-01T10:00:00Z"));
    }

    @Test
    void canBeCancelledOnlyBeforeTheCutoffOfItsValuationDay() {
        FundOrder order = FundOrder.buy(1L, 2L, new BigDecimal("100.00"), FeeSchedule.NONE,
                Instant.parse("2026-12-03T12:00:00Z"), CUTOFF);

        assertTrue(order.cancellableAt(Instant.parse("2026-12-04T10:59:00Z"), CUTOFF));
        assertFalse(order.cancellableAt(Instant.parse("2026-12-04T11:00:00Z"), CUTOFF));
    }
}
