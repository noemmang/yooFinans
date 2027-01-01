package com.noemmang.yoofinans.simulation.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

// Cubre cuánto tarda cada plan, lo puesto y el plan que nunca llega
class GoalInputTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 1, 15);

    private static BigDecimal n(String value) {
        return new BigDecimal(value);
    }

    private static GoalInput.Plan plan(String monthly) {
        return new GoalInput.Plan(n("0"), n(monthly), n("0"));
    }

    @Test
    void comparesHowLongEachPlanTakes() {
        var result = new GoalInput(n("1200"), plan("100"), plan("200"), null).calculate(TODAY);
        var rows = result.blocks().getFirst().rows();

        assertEquals(n("11"), rows.get(1).cells().get(0).number());
        assertEquals(n("5"), rows.get(1).cells().get(1).number());
        assertEquals(n("1200.00"), rows.get(3).cells().get(0).number());
        assertEquals(5, result.headline().months());
    }

    @Test
    void raisesTheTargetWithInflation() {
        var rows = new GoalInput(n("2400"), plan("100"), plan("200"), n("10")).calculate(TODAY)
                .blocks().getFirst().rows();

        assertEquals(n("29"), rows.get(1).cells().get(0).number());
        assertEquals(n("2904.00"), rows.get(5).cells().get(0).number());
    }

    @Test
    void leavesEmptyThePlanThatNeverArrives() {
        var rows = new GoalInput(n("1200"), plan("0"), plan("200"), null).calculate(TODAY).blocks().getFirst().rows();

        assertNull(rows.get(1).cells().get(0).number());
    }
}
