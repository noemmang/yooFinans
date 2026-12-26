package com.noemmang.yoofinans.trading.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.noemmang.yoofinans.trading.domain.TransferredLots.Portion;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

// Reglas del traspaso: importe, participaciones, sin comisión y reparto del coste al fondo de destino
class TransferTest {

    private static final LocalDate DAY = LocalDate.of(2026, 3, 2);

    @Test
    void movesTheWholeAmountWithoutCommission() {
        Transfer transfer = transfer("10", "50", "30");

        assertEquals(new BigDecimal("500.00"), transfer.out().grossAmount());
        assertEquals(new BigDecimal("500.00"), transfer.in().grossAmount());
        assertEquals(new BigDecimal("16.666666"), transfer.in().shares());
        assertEquals(new BigDecimal("0.00"), transfer.out().fee());
        assertEquals(TransactionType.TRANSFER_IN, transfer.in().type());
    }

    @Test
    void rejectsAnAmountThatBuysNothing() {
        assertThrows(AmountTooSmallException.class, () -> transfer("0.000001", "1", "30"));
    }

    @Test
    void keepsDatesAndEveryCentOfTheCost() {
        List<Portion> converted = TransferredLots.convert(List.of(
                portion("2020-01-10", "1", "100.00"),
                portion("2021-01-10", "2", "250.01")), new BigDecimal("10.000000"));

        assertEquals(LocalDate.of(2020, 1, 10), converted.get(0).acquired());
        assertEquals(new BigDecimal("3.333333"), converted.get(0).shares());
        assertEquals(new BigDecimal("6.666667"), converted.get(1).shares());
        assertEquals(new BigDecimal("350.01"), converted.get(0).cost().add(converted.get(1).cost()));
    }

    @Test
    void givesTheCostOfATinyLotToTheNextOne() {
        List<Portion> converted = TransferredLots.convert(List.of(
                portion("2020-01-10", "0.000001", "1.00"),
                portion("2021-01-10", "1000", "500.00")), new BigDecimal("1.000000"));

        assertEquals(1, converted.size());
        assertEquals(new BigDecimal("501.00"), converted.get(0).cost());
    }

    private static Transfer transfer(String shares, String fromPrice, String toPrice) {
        return Transfer.of(1L, 7L, 8L, DAY, new BigDecimal(fromPrice), "TEST", new BigDecimal(toPrice), "TEST", "EUR",
                new BigDecimal(shares));
    }

    private static Portion portion(String date, String shares, String cost) {
        return new Portion(LocalDate.parse(date), new BigDecimal(shares), new BigDecimal(cost), BigDecimal.ZERO,
                BigDecimal.ZERO);
    }
}
