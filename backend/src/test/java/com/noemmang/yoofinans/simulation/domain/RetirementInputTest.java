package com.noemmang.yoofinans.simulation.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

// Cubre capital, objetivo por ingreso con inflación, edad de jubilación y datos inválidos
class RetirementInputTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 1, 15);

    private static BigDecimal n(String value) {
        return new BigDecimal(value);
    }

    private static BigDecimal cell(SimulationResult result, String code) {
        return result.blocks().getFirst().rows().stream().filter(r -> r.code().equals(code)).findFirst()
                .orElseThrow().cells().getFirst().number();
    }

    private static RetirementInput input(String inflation, BigDecimal income, BigDecimal target) {
        return new RetirementInput(30, 40, n("0"), n("1000"), n("0"), n(inflation), n("4"), income, target);
    }

    @Test
    void addsContributionsWithoutInterest() {
        var result = input("0", null, null).calculate(TODAY);

        assertEquals(n("120000.00"), cell(result, "capital"));
        assertEquals(n("400.00"), cell(result, "incomeToday"));
    }

    @Test
    void needsTheYearlyIncomeDividedByTheWithdrawalRate() {
        var result = input("0", n("500"), null).calculate(TODAY);

        assertEquals(n("150000.00"), cell(result, "target"));
        assertEquals(n("0"), cell(result, "reaches"));
        assertEquals(n("1250.00"), cell(result, "requiredMonthly"));
        assertEquals(n("43"), cell(result, "reachAge"));
    }

    @Test
    void raisesTheTargetWithInflation() {
        var result = input("10", null, n("100000")).calculate(TODAY);

        assertEquals(n("259374.25"), cell(result, "target"));
    }

    @Test
    void rejectsTwoTargetsOrARetirementInThePast() {
        assertThrows(SimulationException.class, () -> input("0", n("1"), n("1")).validate());
        assertThrows(SimulationException.class, () -> new RetirementInput(40, 40, n("0"), n("1"), n("1"), n("1"),
                n("4"), null, null).validate());
    }
}
