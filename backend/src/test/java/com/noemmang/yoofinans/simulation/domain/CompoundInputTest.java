package com.noemmang.yoofinans.simulation.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

// Cubre capitalización mensual, aportación el primer día, variaciones y límites
class CompoundInputTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 1, 15);

    private static BigDecimal n(String value) {
        return new BigDecimal(value);
    }

    @Test
    void compoundsMonthlyWithOneColumnPerVariation() {
        var input = new CompoundInput(n("1000"), n("0"), ContributionFrequency.MONTHLY, n("12"), 1, n("-12"), null);

        var block = input.calculate(TODAY).blocks().getFirst();

        assertEquals(java.util.List.of("base", "variation1"), block.columns());
        assertEquals(n("1126.83"), block.rows().get(1).cells().get(0).number());
        assertEquals(n("1000.00"), block.rows().get(1).cells().get(1).number());
    }

    @Test
    void contributesAtTheStartOfEachPeriod() {
        var input = new CompoundInput(n("0"), n("300"), ContributionFrequency.QUARTERLY, n("0"), 2, null, null);

        assertEquals(n("2400.00"), input.calculate(TODAY).headline().value());
    }

    @Test
    void rejectsAVariationThatLeavesTheRateOutOfRange() {
        var input = new CompoundInput(n("0"), n("1"), ContributionFrequency.MONTHLY, n("40"), 5, n("20"), null);

        assertThrows(SimulationException.class, input::validate);
    }
}
