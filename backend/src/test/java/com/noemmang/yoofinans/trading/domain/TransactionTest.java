package com.noemmang.yoofinans.trading.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.noemmang.yoofinans.portfolio.domain.FeeSchedule;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

// Cálculo de compras y ventas: participaciones redondeadas hacia abajo, importes a céntimos, comisiones y rechazos de importes inválidos
class TransactionTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 3);
    private static final FeeSchedule FEES = new FeeSchedule(new BigDecimal("1"), new BigDecimal("0.25"),
            new BigDecimal("2"), new BigDecimal("0.5"));

    private static BigDecimal number(String value) {
        return new BigDecimal(value);
    }

    private static Transaction buy(String price, String amount, FeeSchedule fees) {
        return Transaction.buy(1L, 2L, DAY, number(price), "TEST", "EUR", number(amount), fees);
    }

    private static Transaction sell(String price, String shares, FeeSchedule fees) {
        return Transaction.sell(1L, 2L, DAY, number(price), "TEST", "EUR", number(shares), fees);
    }

    @Test
    void buyKeepsTheDataOfTheExecutionAndLeavesIdAndRequestDateEmpty() {
        Transaction transaction = buy("100.000000", "1000", FeeSchedule.NONE);

        assertEquals(TransactionType.BUY, transaction.type());
        assertEquals(1L, transaction.portfolioId());
        assertEquals(2L, transaction.instrumentId());
        assertEquals(DAY, transaction.executionDate());
        assertEquals(number("100.000000"), transaction.price());
        assertEquals("TEST", transaction.priceSource());
        assertEquals("EUR", transaction.currency());
        assertNull(transaction.id());
        assertNull(transaction.requestedAt());
    }

    @Test
    void buyComputesTheSharesFromTheAmountAndThePrice() {
        Transaction transaction = buy("125.000000", "1000", FeeSchedule.NONE);

        assertEquals(number("8.000000"), transaction.shares());
        assertEquals(number("1000.00"), transaction.grossAmount());
        assertEquals(number("0.00"), transaction.fee());
    }

    @Test
    void buyRoundsTheSharesDownToSixDecimals() {
        Transaction transaction = buy("3.000000", "10", FeeSchedule.NONE);

        assertEquals(number("3.333333"), transaction.shares());
        assertEquals(number("10.00"), transaction.grossAmount());
    }

    @Test
    void buyChargesTheFeeOnTheInvestedAmount() {
        Transaction transaction = buy("100.000000", "1000", FEES);

        assertEquals(number("10.000000"), transaction.shares());
        assertEquals(number("1000.00"), transaction.grossAmount());
        assertEquals(number("3.50"), transaction.fee());
    }

    @Test
    void buyRejectsZeroNegativeAndMoreThanTwoDecimalsAmounts() {
        assertThrows(IllegalArgumentException.class, () -> buy("100.000000", "0", FeeSchedule.NONE));
        assertThrows(IllegalArgumentException.class, () -> buy("100.000000", "-5.00", FeeSchedule.NONE));
        assertThrows(IllegalArgumentException.class, () -> buy("100.000000", "10.001", FeeSchedule.NONE));
    }

    @Test
    void buyRejectsAnAmountThatDoesNotBuyAnyShare() {
        assertThrows(AmountTooSmallException.class, () -> buy("10000000.000000", "0.01", FeeSchedule.NONE));
    }

    @Test
    void sellComputesTheGrossAmountFromTheSharesAndThePrice() {
        Transaction transaction = sell("200.000000", "4", FeeSchedule.NONE);

        assertEquals(TransactionType.SELL, transaction.type());
        assertEquals(number("4.000000"), transaction.shares());
        assertEquals(number("800.00"), transaction.grossAmount());
        assertEquals(number("0.00"), transaction.fee());
    }

    @Test
    void sellRoundsTheGrossAmountToCentsHalfUp() {
        assertEquals(number("0.13"), sell("0.125000", "1", FeeSchedule.NONE).grossAmount());
    }

    @Test
    void sellChargesTheFeeOnTheGrossAmount() {
        Transaction transaction = sell("200.000000", "4", FEES);

        assertEquals(number("800.00"), transaction.grossAmount());
        assertEquals(number("6.00"), transaction.fee());
    }

    @Test
    void sellAllowsAFeeEqualToTheGrossAmount() {
        FeeSchedule fixedFee = new FeeSchedule(BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("5"), BigDecimal.ZERO);

        assertEquals(number("5.00"), sell("5.000000", "1", fixedFee).fee());
    }

    @Test
    void sellRejectsAFeeGreaterThanTheGrossAmount() {
        FeeSchedule fixedFee = new FeeSchedule(BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("5"), BigDecimal.ZERO);

        assertThrows(CommissionExceedsProceedsException.class, () -> sell("3.000000", "1", fixedFee));
    }

    @Test
    void sellRejectsZeroNegativeAndMoreThanSixDecimalsShares() {
        assertThrows(IllegalArgumentException.class, () -> sell("100.000000", "0", FeeSchedule.NONE));
        assertThrows(IllegalArgumentException.class, () -> sell("100.000000", "-1", FeeSchedule.NONE));
        assertThrows(IllegalArgumentException.class, () -> sell("100.000000", "0.0000001", FeeSchedule.NONE));
    }

    @Test
    void sellRejectsSharesWorthLessThanACent() {
        assertThrows(AmountTooSmallException.class, () -> sell("100.000000", "0.000001", FeeSchedule.NONE));
    }
}
