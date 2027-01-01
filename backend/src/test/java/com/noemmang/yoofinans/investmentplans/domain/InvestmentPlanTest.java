package com.noemmang.yoofinans.investmentplans.domain;

import com.noemmang.yoofinans.marketdata.domain.MarketPrice;
import com.noemmang.yoofinans.marketdata.domain.ValidationStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

// Fechas de los planes: fin de mes, sesiones siguientes, precios sospechosos y huecos
class InvestmentPlanTest {

    private static final LocalDate JAN_31 = LocalDate.of(2026, 1, 31);

    private static InvestmentPlan plan(Frequency frequency, LocalDate start, int executions) {
        return new InvestmentPlan(1L, 2L, 3L, new BigDecimal("100.00"), frequency, start, executions);
    }

    private static MarketPrice price(String date, ValidationStatus status) {
        return new MarketPrice(3L, LocalDate.parse(date), new BigDecimal("10"), "EUR", "TEST", status);
    }

    private static MarketPrice price(String date) {
        return price(date, ValidationStatus.VALID);
    }

    @Test
    void keepsTheDayOfTheMonthAfterAShortMonth() {
        assertEquals(LocalDate.of(2026, 2, 28), plan(Frequency.MONTHLY, JAN_31, 1).nextDate());
        assertEquals(LocalDate.of(2026, 3, 31), plan(Frequency.MONTHLY, JAN_31, 2).nextDate());
    }

    @Test
    void buysEachPeriodAtTheFirstSessionFromItsDate() {
        LocalDate saturday = LocalDate.of(2026, 12, 5);
        List<MarketPrice> prices = List.of(price("2026-12-07"), price("2026-12-11"), price("2026-12-14"));

        InvestmentPlan.Due due = plan(Frequency.WEEKLY, saturday, 0).due(prices);

        assertEquals(List.of(price("2026-12-07"), price("2026-12-14")), due.sessions());
        assertEquals(LocalDate.of(2026, 12, 19), due.plan().nextDate());
    }

    @Test
    void skipsSuspectPricesAndPeriodsWithoutPrices() {
        List<MarketPrice> prices = List.of(price("2026-12-01", ValidationStatus.SUSPECT), price("2026-12-02"),
                price("2026-12-22"));

        InvestmentPlan.Due due = plan(Frequency.WEEKLY, LocalDate.of(2026, 12, 1), 0).due(prices);

        // El periodo del 8 no tiene sesión en 7 días y se omite; el del 15 tampoco
        assertEquals(List.of(price("2026-12-02"), price("2026-12-22")), due.sessions());
        assertEquals(4, due.plan().executions());
        assertEquals(List.of(LocalDate.of(2026, 12, 8), LocalDate.of(2026, 12, 15)), due.skipped());
    }

    @Test
    void aDailyPlanBuysOnceInEachSession() {
        List<MarketPrice> prices = List.of(price("2026-12-07"), price("2026-12-08"), price("2026-12-22"));

        InvestmentPlan.Due due = plan(Frequency.DAILY, LocalDate.of(2026, 12, 5), 0).due(prices);

        // El fin de semana anterior y el hueco no acumulan compras
        assertEquals(prices, due.sessions());
        assertEquals(LocalDate.of(2026, 12, 23), due.plan().nextDate());
    }

    @Test
    void addsThreeMonthsOrOneYear() {
        assertEquals(LocalDate.of(2026, 4, 30), plan(Frequency.QUARTERLY, JAN_31, 1).nextDate());
        assertEquals(LocalDate.of(2027, 1, 31), plan(Frequency.ANNUAL, JAN_31, 1).nextDate());
    }

    @Test
    void waitsWhenTheSessionDoesNotExistYet() {
        InvestmentPlan plan = plan(Frequency.MONTHLY, JAN_31, 0);

        assertEquals(plan, plan.due(List.of()).plan());
    }
}
