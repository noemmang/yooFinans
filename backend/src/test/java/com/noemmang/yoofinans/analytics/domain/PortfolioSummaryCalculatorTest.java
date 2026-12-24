package com.noemmang.yoofinans.analytics.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.noemmang.yoofinans.analytics.domain.PortfolioSummaryCalculator.Quote;
import com.noemmang.yoofinans.marketdata.domain.MarketPrice;
import com.noemmang.yoofinans.marketdata.domain.ValidationStatus;
import com.noemmang.yoofinans.portfolio.domain.FeeSchedule;
import com.noemmang.yoofinans.portfolio.domain.Portfolio;
import com.noemmang.yoofinans.trading.domain.Transaction;
import com.noemmang.yoofinans.trading.domain.TransactionType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

// Reglas de dinero del resumen: FIFO, reparto del coste sin perder céntimos, comisiones, rentabilidad y distribución
class PortfolioSummaryCalculatorTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 1);

    private static BigDecimal dec(String value) {
        return new BigDecimal(value);
    }

    private static Transaction tx(TransactionType type, String shares, String gross, String fee) {
        return new Transaction(null, 1L, 7L, type, null, DAY, dec("1.000000"), "TEST", dec(shares), dec(gross),
                dec(fee), "EUR");
    }

    private static Portfolio portfolio() {
        return new Portfolio(1L, 2L, "Test", "EUR", FeeSchedule.NONE, null);
    }

    private static Map<Long, Quote> quote(String close) {
        return Map.of(7L, new Quote("SXR8", "S&P 500",
                new MarketPrice(7L, DAY, dec(close), "EUR", "TEST", ValidationStatus.VALID)));
    }

    @Test
    void anEmptyPortfolioHasNothingInvestedAndNoGain() {
        PortfolioSummary summary = PortfolioSummaryCalculator.summarize(portfolio(), List.of(), Map.of());

        assertEquals(dec("0.00"), summary.invested());
        assertEquals(dec("0.00"), summary.totalGain());
        assertEquals(dec("0.00"), summary.returnPercent());
    }

    // Compra 2 por 200 y 2 por 400 (1 de comisión cada una) y vende 3 por 750 (1 de comisión): coste vendido 401,50
    @Test
    void sellsTheOldestSharesFirstAndIncludesFeesInTheResult() {
        List<Transaction> history = List.of(tx(TransactionType.BUY, "2.000000", "200.00", "1.00"),
                tx(TransactionType.BUY, "2.000000", "400.00", "1.00"),
                tx(TransactionType.SELL, "3.000000", "750.00", "1.00"));

        PortfolioSummary summary = PortfolioSummaryCalculator.summarize(portfolio(), history, quote("250.000000"));

        assertEquals(dec("347.50"), summary.realizedGain());
        assertEquals(dec("200.50"), summary.costBasis());
        assertEquals(dec("250.00"), summary.marketValue());
        assertEquals(dec("49.50"), summary.unrealizedGain());
        assertEquals(dec("397.00"), summary.totalGain());
        assertEquals(dec("602.00"), summary.invested());
        assertEquals(dec("749.00"), summary.withdrawn());
        assertEquals(dec("65.95"), summary.returnPercent());
        assertEquals(dec("3.00"), summary.feesPaid());
        assertEquals(dec("100.00"), summary.positions().get(0).weightPercent());
        assertEquals(dec("100.00"), summary.positions().get(0).costWeightPercent());
        // 49,50 de ganancia sobre 200,50 de coste
        assertEquals(dec("24.69"), summary.positions().get(0).returnPercent());
    }

    @Test
    void splittingALotNeverLosesACent() {
        List<Transaction> history = List.of(tx(TransactionType.BUY, "3.000000", "100.00", "0.00"),
                tx(TransactionType.SELL, "1.000000", "40.00", "0.00"),
                tx(TransactionType.SELL, "1.000000", "40.00", "0.00"),
                tx(TransactionType.SELL, "1.000000", "40.00", "0.00"));

        PortfolioSummary summary = PortfolioSummaryCalculator.summarize(portfolio(), history, Map.of());

        assertEquals(dec("20.00"), summary.realizedGain());
        assertEquals(dec("0.00"), summary.costBasis());
        assertEquals(0, summary.positions().size());
    }

    @Test
    void rejectsAHistoryThatSellsMoreThanWasBought() {
        List<Transaction> history = List.of(tx(TransactionType.SELL, "1.000000", "40.00", "0.00"));

        assertThrows(IllegalStateException.class,
                () -> PortfolioSummaryCalculator.summarize(portfolio(), history, Map.of()));
    }
}
