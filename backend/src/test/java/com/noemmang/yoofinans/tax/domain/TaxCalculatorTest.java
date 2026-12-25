package com.noemmang.yoofinans.tax.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.noemmang.yoofinans.instruments.domain.InstrumentType;
import com.noemmang.yoofinans.trading.domain.Transaction;
import com.noemmang.yoofinans.trading.domain.TransactionType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

// Reglas fiscales: tramos, FIFO, regla de los dos meses y compensación de pérdidas a cuatro años
class TaxCalculatorTest {

    private static final Map<Long, TaxCalculator.Security> SECURITIES =
            Map.of(1L, new TaxCalculator.Security("IE00B5BMR087", InstrumentType.ETF, "SXR8", "S&P 500"));

    @Test
    void appliesEachRateOnlyToItsBracket() {
        assertEquals(new BigDecimal("0.00"), SpanishSavingsTax.tax(BigDecimal.ZERO));
        assertEquals(new BigDecimal("1140.00"), SpanishSavingsTax.tax(new BigDecimal("6000")));
        assertEquals(new BigDecimal("1980.00"), SpanishSavingsTax.tax(new BigDecimal("10000")));
        assertEquals(new BigDecimal("74880.00"), SpanishSavingsTax.tax(new BigDecimal("310000")));
    }

    @Test
    void taxesTheOldestSharesFirstWithBothFees() {
        TaxReport report = estimate(
                tx(TransactionType.BUY, "2026-01-10", "1", "100", "1"),
                tx(TransactionType.BUY, "2026-02-10", "1", "200", "1"),
                tx(TransactionType.SELL, "2026-06-10", "1", "300", "1"));

        TaxReport.Year year = report.years().get(0);
        assertEquals(new BigDecimal("198.00"), year.taxableBase());
        assertEquals(new BigDecimal("37.62"), year.estimatedTax());
    }

    @Test
    void defersALossUntilTheRepurchasedSharesAreSold() {
        List<Transaction> history = List.of(
                tx(TransactionType.BUY, "2026-01-10", "10", "1000", "0"),
                tx(TransactionType.SELL, "2026-06-10", "10", "800", "0"),
                tx(TransactionType.BUY, "2026-07-10", "5", "400", "0"));

        TaxReport blocked = estimate(history.toArray(Transaction[]::new));

        assertEquals(new BigDecimal("100.00"), blocked.pendingDeferredLoss());
        assertEquals(new BigDecimal("100.00"), blocked.years().get(0).losses());

        TaxReport released = estimate(history.get(0), history.get(1), history.get(2),
                tx(TransactionType.SELL, "2026-11-10", "5", "500", "0"));

        assertEquals(new BigDecimal("0.00"), released.pendingDeferredLoss());
        assertEquals(new BigDecimal("-100.00"), released.years().get(0).netResult());
        assertEquals(new BigDecimal("100.00"), released.years().get(0).sales().get(1).recoveredLoss());
        assertEquals(new BigDecimal("0.00"), released.years().get(0).gains());
    }

    @Test
    void sharesBoughtBeforeTheSaleAndStillHeldAlsoDeferTheLoss() {
        TaxReport report = estimate(
                tx(TransactionType.BUY, "2026-05-10", "10", "1000", "0"),
                tx(TransactionType.SELL, "2026-06-10", "5", "400", "0"));

        assertEquals(new BigDecimal("100.00"), report.pendingDeferredLoss());
        assertEquals(new BigDecimal("0.00"), report.years().get(0).netResult());
    }

    @Test
    void marksARecentLossAsProvisional() {
        TaxReport report = estimate(
                tx(TransactionType.BUY, "2026-01-10", "1", "100", "0"),
                tx(TransactionType.SELL, "2026-12-01", "1", "90", "0"));

        assertTrue(report.years().get(0).sales().get(0).provisional());
        assertFalse(report.years().get(0).closed());
    }

    @Test
    void offsetsPriorLossesOnlyDuringFourYears() {
        TaxReport inTime = estimate(
                tx(TransactionType.BUY, "2026-01-10", "2", "2000", "0"),
                tx(TransactionType.SELL, "2026-06-10", "2", "1500", "0"),
                tx(TransactionType.BUY, "2030-01-10", "1", "100", "0"),
                tx(TransactionType.SELL, "2030-06-10", "1", "400", "0"));

        assertEquals(new BigDecimal("300.00"), inTime.years().get(1).appliedPriorLosses());
        assertEquals(new BigDecimal("0.00"), inTime.years().get(1).pendingLosses());

        TaxReport expired = estimate(
                tx(TransactionType.BUY, "2026-01-10", "2", "2000", "0"),
                tx(TransactionType.SELL, "2026-06-10", "2", "1500", "0"),
                tx(TransactionType.BUY, "2031-01-10", "1", "100", "0"),
                tx(TransactionType.SELL, "2031-06-10", "1", "400", "0"));

        assertEquals(new BigDecimal("300.00"), expired.years().get(1).taxableBase());
        assertTrue(expired.years().get(1).provisionalRules());
    }

    private static TaxReport estimate(Transaction... history) {
        return TaxCalculator.estimate("EUR", List.of(history), SECURITIES, LocalDate.of(2026, 12, 25));
    }

    // Operación con su importe bruto y su comisión; el precio no interviene en el cálculo
    private static Transaction tx(TransactionType type, String date, String shares, String gross, String fee) {
        return new Transaction(null, 1L, 1L, type, null, LocalDate.parse(date), BigDecimal.ONE, "TEST",
                new BigDecimal(shares).setScale(6), new BigDecimal(gross).setScale(2),
                new BigDecimal(fee).setScale(2), "EUR");
    }
}
