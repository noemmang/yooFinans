package com.noemmang.yoofinans.simulation.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.noemmang.yoofinans.portfolio.domain.FeeSchedule;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

// Cubre las frecuencias de aportación, comisión, redondeo y huecos del histórico
class SimulationCalculatorTest {

    private static final Map<Long, BigDecimal> ALL = Map.of(1L, new BigDecimal("100"));

    @Test
    void buysOncePerMonthAndAddsTheFeeOnTop() {
        var closes = new TreeMap<LocalDate, Map<Long, BigDecimal>>();
        closes.put(LocalDate.of(2026, 9, 29), Map.of(1L, new BigDecimal("10")));
        closes.put(LocalDate.of(2026, 9, 30), Map.of(1L, new BigDecimal("12")));
        closes.put(LocalDate.of(2026, 10, 1), Map.of(1L, new BigDecimal("20")));
        var fee = new FeeSchedule(BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);

        var result = SimulationCalculator.simulate(new BigDecimal("100.00"), ContributionFrequency.MONTHLY, ALL,
                fee, closes);

        assertEquals(0, result.invested().compareTo(new BigDecimal("200")));
        assertEquals(0, result.fees().compareTo(new BigDecimal("2")));
        assertEquals(new BigDecimal("300.00"), result.value());
        assertEquals(new BigDecimal("48.51"), result.returnPercent());
    }

    @Test
    void buysAtTheFirstSessionOfEachChosenPeriod() {
        var closes = new TreeMap<LocalDate, Map<Long, BigDecimal>>();
        for (String date : new String[] { "2025-12-29", "2025-12-31", "2026-01-02", "2026-01-05" }) {
            closes.put(LocalDate.parse(date), Map.of(1L, BigDecimal.TEN));
        }

        assertEquals(4, contributions(ContributionFrequency.DAILY, closes));
        // La semana del 29 de diciembre cruza el año y cuenta una sola vez
        assertEquals(2, contributions(ContributionFrequency.WEEKLY, closes));
        assertEquals(2, contributions(ContributionFrequency.MONTHLY, closes));
        assertEquals(2, contributions(ContributionFrequency.QUARTERLY, closes));
        assertEquals(2, contributions(ContributionFrequency.ANNUAL, closes));
    }

    private static int contributions(ContributionFrequency frequency,
                                     TreeMap<LocalDate, Map<Long, BigDecimal>> closes) {
        return SimulationCalculator.simulate(BigDecimal.TEN, frequency, ALL, FeeSchedule.NONE, closes).points().size();
    }

    @Test
    void rejectsHistoryWithGaps() {
        var closes = new TreeMap<LocalDate, Map<Long, BigDecimal>>();
        closes.put(LocalDate.of(2026, 9, 1), Map.of(1L, BigDecimal.TEN));
        closes.put(LocalDate.of(2026, 9, 20), Map.of(1L, BigDecimal.TEN));

        assertThrows(SimulationException.class,
                () -> SimulationCalculator.simulate(BigDecimal.TEN, ContributionFrequency.MONTHLY, ALL, FeeSchedule.NONE, closes));
    }
}
