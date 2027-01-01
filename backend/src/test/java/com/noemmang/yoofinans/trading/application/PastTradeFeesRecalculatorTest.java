package com.noemmang.yoofinans.trading.application;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.noemmang.yoofinans.portfolio.domain.FeeSchedule;
import com.noemmang.yoofinans.trading.domain.CommissionExceedsProceedsException;
import com.noemmang.yoofinans.trading.domain.Transaction;
import com.noemmang.yoofinans.trading.domain.TransactionType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

// Cubre que las comisiones nuevas llegan al historial: compras y ventas sí, traspasos no
class PastTradeFeesRecalculatorTest {

    private static final FeeSchedule FEES = new FeeSchedule(n("1"), n("1"), n("2"), n("0"));

    private final TransactionRepository transactions = mock(TransactionRepository.class);
    private final PastTradeFeesRecalculator recalculator = new PastTradeFeesRecalculator(transactions);

    @Test
    void appliesTheNewFeesToPastBuysAndSells() {
        when(transactions.findAllByPortfolioId(5L)).thenReturn(List.of(transaction(1L, TransactionType.BUY, "100.00"),
                transaction(2L, TransactionType.SELL, "100.00"), transaction(3L, TransactionType.TRANSFER_OUT, "100.00")));

        recalculator.recalculate(5L, FEES);

        verify(transactions).updateFee(1L, n("2.00"));
        verify(transactions).updateFee(2L, n("2.00"));
        verify(transactions, never()).updateFee(org.mockito.ArgumentMatchers.eq(3L), any());
    }

    @Test
    void rejectsFeesHigherThanAPastSale() {
        when(transactions.findAllByPortfolioId(5L)).thenReturn(List.of(transaction(1L, TransactionType.SELL, "1.00")));

        assertThrows(CommissionExceedsProceedsException.class, () -> recalculator.recalculate(5L, FEES));
    }

    private static Transaction transaction(Long id, TransactionType type, String gross) {
        return new Transaction(id, 5L, 9L, type, Instant.now(), LocalDate.of(2026, 1, 2), n("10"), "test",
                n("1.000000"), n(gross), n("0.00"), "EUR");
    }

    private static BigDecimal n(String value) {
        return new BigDecimal(value);
    }
}
