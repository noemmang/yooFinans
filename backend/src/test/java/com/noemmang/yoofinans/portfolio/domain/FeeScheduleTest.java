package com.noemmang.yoofinans.portfolio.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

// Reglas de las comisiones: fijo más porcentaje, redondeo a céntimos hacia arriba, decimales y rangos permitidos
class FeeScheduleTest {

    private static BigDecimal money(String value) {
        return new BigDecimal(value);
    }

    private static FeeSchedule fees(String buyFixed, String buyPercent, String sellFixed, String sellPercent) {
        return new FeeSchedule(money(buyFixed), money(buyPercent), money(sellFixed), money(sellPercent));
    }

    @Test
    void noneChargesNothing() {
        assertEquals(money("0.00"), FeeSchedule.NONE.buyFee(money("1000.00")));
        assertEquals(money("0.00"), FeeSchedule.NONE.sellFee(money("1000.00")));
    }

    @Test
    void addsTheFixedFeeAndThePercentageOfTheAmount() {
        FeeSchedule schedule = fees("1", "0.25", "2", "0.5");

        assertEquals(money("3.50"), schedule.buyFee(money("1000.00")));
        assertEquals(money("7.00"), schedule.sellFee(money("1000.00")));
    }

    @Test
    void chargesOnlyTheFixedFeeWhenThePercentageIsZero() {
        assertEquals(money("1.00"), fees("1", "0", "1", "0").buyFee(money("5000.00")));
    }

    @Test
    void chargesOnlyThePercentageWhenTheFixedFeeIsZero() {
        assertEquals(money("12.50"), fees("0", "0.25", "0", "0").buyFee(money("5000.00")));
    }

    @Test
    void roundsThePercentagePartToCentsHalfUp() {
        assertEquals(money("0.03"), fees("0", "0.25", "0", "0").buyFee(money("10.10")));
        assertEquals(money("0.13"), fees("0", "10", "0", "0").buyFee(money("1.25")));
    }

    @Test
    void usesTheBuyValuesForBuysAndTheSellValuesForSells() {
        FeeSchedule schedule = fees("1", "0", "5", "0");

        assertEquals(money("1.00"), schedule.buyFee(money("100.00")));
        assertEquals(money("5.00"), schedule.sellFee(money("100.00")));
    }

    @Test
    void storesFixedFeesWithTwoDecimalsAndPercentagesWithFour() {
        FeeSchedule schedule = fees("1", "0.25", "2.5", "0");

        assertEquals(money("1.00"), schedule.buyFixed());
        assertEquals(money("0.2500"), schedule.buyPercent());
        assertEquals(money("2.50"), schedule.sellFixed());
        assertEquals(money("0.0000"), schedule.sellPercent());
    }

    @Test
    void acceptsTheMaximumValues() {
        FeeSchedule schedule = fees("1000", "10", "1000", "10");

        assertEquals(money("1000.00"), schedule.buyFixed());
        assertEquals(money("10.0000"), schedule.sellPercent());
    }

    @Test
    void rejectsValuesAboveTheMaximum() {
        assertThrows(IllegalArgumentException.class, () -> fees("1000.01", "0", "0", "0"));
        assertThrows(IllegalArgumentException.class, () -> fees("0", "10.0001", "0", "0"));
        assertThrows(IllegalArgumentException.class, () -> fees("0", "0", "1000.01", "0"));
        assertThrows(IllegalArgumentException.class, () -> fees("0", "0", "0", "10.0001"));
    }

    @Test
    void rejectsNegativeValues() {
        assertThrows(IllegalArgumentException.class, () -> fees("-0.01", "0", "0", "0"));
        assertThrows(IllegalArgumentException.class, () -> fees("0", "-0.0001", "0", "0"));
    }

    @Test
    void rejectsMoreDecimalsThanAllowed() {
        assertThrows(IllegalArgumentException.class, () -> fees("1.001", "0", "0", "0"));
        assertThrows(IllegalArgumentException.class, () -> fees("0", "0.00001", "0", "0"));
    }

    @Test
    void rejectsMissingValues() {
        assertThrows(NullPointerException.class, () -> new FeeSchedule(null, money("0"), money("0"), money("0")));
    }
}
