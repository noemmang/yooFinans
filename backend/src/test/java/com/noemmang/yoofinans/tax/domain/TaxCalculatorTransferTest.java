package com.noemmang.yoofinans.tax.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.noemmang.yoofinans.instruments.domain.InstrumentType;
import com.noemmang.yoofinans.trading.domain.Transaction;
import com.noemmang.yoofinans.trading.domain.TransactionType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

// Fiscalidad del traspaso: no tributa, conserva coste, fecha de adquisición y pérdida aplazada
class TaxCalculatorTransferTest {

    private static final Map<Long, TaxCalculator.Security> SECURITIES = Map.of(
            1L, new TaxCalculator.Security("IE00B03HCZ61", InstrumentType.FUND, "A", "Fondo A"),
            2L, new TaxCalculator.Security("IE0032126645", InstrumentType.FUND, "B", "Fondo B"));

    @Test
    void doesNotTaxTheTransferAndKeepsTheOriginalCost() {
        List<Transaction> history = List.of(
                tx(1, 1L, TransactionType.BUY, "2024-01-10", "10", "1000", null),
                tx(2, 1L, TransactionType.TRANSFER_OUT, "2025-03-10", "10", "1500", null),
                tx(3, 2L, TransactionType.TRANSFER_IN, "2025-03-10", "30", "1500", 2L));

        assertTrue(estimate(history).years().isEmpty());

        TaxReport report = estimate(List.of(history.get(0), history.get(1), history.get(2),
                tx(4, 2L, TransactionType.SELL, "2026-06-10", "30", "1800", null)));

        assertEquals(new BigDecimal("1000.00"), report.years().get(0).sales().get(0).cost());
        assertEquals(new BigDecimal("800.00"), report.years().get(0).taxableBase());
    }

    @Test
    void sellsTransferredSharesBeforeNewerOnesByAcquisitionDate() {
        TaxReport report = estimate(List.of(
                tx(1, 1L, TransactionType.BUY, "2023-01-10", "10", "1000", null),
                tx(2, 2L, TransactionType.BUY, "2024-01-10", "10", "3000", null),
                tx(3, 1L, TransactionType.TRANSFER_OUT, "2025-03-10", "10", "2000", null),
                tx(4, 2L, TransactionType.TRANSFER_IN, "2025-03-10", "10", "2000", 3L),
                tx(5, 2L, TransactionType.SELL, "2026-06-10", "10", "2500", null)));

        assertEquals(new BigDecimal("1000.00"), report.years().get(0).sales().get(0).cost());
    }

    @Test
    void movesADeferredLossToTheDestination() {
        List<Transaction> history = List.of(
                tx(1, 1L, TransactionType.BUY, "2026-01-10", "10", "1000", null),
                tx(2, 1L, TransactionType.SELL, "2026-06-10", "5", "400", null),
                tx(3, 1L, TransactionType.TRANSFER_OUT, "2026-07-10", "5", "450", null),
                tx(4, 2L, TransactionType.TRANSFER_IN, "2026-07-10", "9", "450", 3L));

        assertEquals(new BigDecimal("100.00"), estimate(history).pendingDeferredLoss());

        TaxReport released = estimate(List.of(history.get(0), history.get(1), history.get(2), history.get(3),
                tx(5, 2L, TransactionType.SELL, "2026-11-10", "9", "500", null)));

        assertEquals(new BigDecimal("0.00"), released.pendingDeferredLoss());
        assertEquals(new BigDecimal("100.00"), released.years().get(0).sales().get(1).recoveredLoss());
    }

    @Test
    void countsATransferIntoTheSameFundAsARepurchase() {
        TaxReport report = estimate(List.of(
                tx(1, 1L, TransactionType.BUY, "2024-01-10", "10", "1000", null),
                tx(2, 2L, TransactionType.BUY, "2024-01-10", "10", "1000", null),
                tx(3, 1L, TransactionType.SELL, "2026-06-10", "10", "800", null),
                tx(4, 2L, TransactionType.TRANSFER_OUT, "2026-07-10", "10", "1000", null),
                tx(5, 1L, TransactionType.TRANSFER_IN, "2026-07-10", "12", "1000", 4L)));

        assertEquals(new BigDecimal("200.00"), report.pendingDeferredLoss());
    }

    private static TaxReport estimate(List<Transaction> history) {
        return TaxCalculator.estimate("EUR", history, SECURITIES, LocalDate.of(2026, 12, 26));
    }

    private static Transaction tx(long id, Long instrument, TransactionType type, String date, String shares,
                                  String gross, Long source) {
        return new Transaction(id, 1L, instrument, type, null, LocalDate.parse(date), BigDecimal.ONE, "TEST",
                new BigDecimal(shares).setScale(6), new BigDecimal(gross).setScale(2), new BigDecimal("0.00"), "EUR",
                source);
    }
}
