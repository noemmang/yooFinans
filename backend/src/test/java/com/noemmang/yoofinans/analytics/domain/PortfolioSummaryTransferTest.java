package com.noemmang.yoofinans.analytics.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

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

// Un traspaso no es dinero aportado ni retirado ni realiza ganancia
class PortfolioSummaryTransferTest {

    @Test
    void carriesTheCostToTheDestinationFund() {
        Portfolio portfolio = new Portfolio(1L, 2L, "Test", "EUR", FeeSchedule.NONE, null);
        Quote quote = new Quote("B", "Fondo B", new MarketPrice(8L, LocalDate.of(2026, 3, 2), new BigDecimal("60"),
                "EUR", "TEST", ValidationStatus.VALID));

        PortfolioSummary summary = PortfolioSummaryCalculator.summarize(portfolio, List.of(
                tx(1, 7L, TransactionType.BUY, "10", "1000", null),
                tx(2, 7L, TransactionType.TRANSFER_OUT, "10", "1500", null),
                tx(3, 8L, TransactionType.TRANSFER_IN, "30", "1500", 2L)), Map.of(8L, quote));

        assertEquals(new BigDecimal("1000.00"), summary.invested());
        assertEquals(new BigDecimal("0.00"), summary.withdrawn());
        assertEquals(new BigDecimal("0.00"), summary.realizedGain());
        assertEquals(new BigDecimal("1000.00"), summary.costBasis());
        assertEquals(new BigDecimal("800.00"), summary.totalGain());
    }

    private static Transaction tx(long id, Long instrument, TransactionType type, String shares, String gross,
                                  Long source) {
        return new Transaction(id, 1L, instrument, type, null, LocalDate.of(2026, 3, 2), BigDecimal.ONE, "TEST",
                new BigDecimal(shares).setScale(6), new BigDecimal(gross).setScale(2), new BigDecimal("0.00"), "EUR",
                source);
    }
}
