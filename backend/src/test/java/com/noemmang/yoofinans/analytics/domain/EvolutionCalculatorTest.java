package com.noemmang.yoofinans.analytics.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.noemmang.yoofinans.portfolio.domain.FeeSchedule;
import com.noemmang.yoofinans.portfolio.domain.Portfolio;
import com.noemmang.yoofinans.trading.domain.Transaction;
import com.noemmang.yoofinans.trading.domain.TransactionType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

// Reglas de la serie: dinero aportado y participaciones de cada fecha y sesiones sin precio omitidas
class EvolutionCalculatorTest {

    private static final LocalDate D1 = LocalDate.of(2026, 12, 1);
    private static final LocalDate D2 = D1.plusDays(1);
    private static final LocalDate D3 = D1.plusDays(2);
    private static final Portfolio PORTFOLIO =
            new Portfolio(1L, 2L, "Test", "EUR", FeeSchedule.NONE, null);

    private static BigDecimal dec(String value) {
        return new BigDecimal(value);
    }

    private static Transaction tx(long instrument, TransactionType type, LocalDate date, String shares, String gross) {
        return new Transaction(null, 1L, instrument, type, null, date, dec("100.000000"), "TEST", dec(shares),
                dec(gross), dec("1.00"), "EUR");
    }

    @Test
    void followsContributionsAndSharesThroughEachSession() {
        List<Transaction> history = List.of(tx(7, TransactionType.BUY, D1, "2.000000", "200.00"),
                tx(7, TransactionType.SELL, D3, "1.000000", "150.00"));

        PortfolioEvolution evolution = EvolutionCalculator.evolve(PORTFOLIO, history,
                Map.of(7L, Map.of(D1, dec("100"), D2, dec("120"), D3, dec("150"))));

        assertEquals(List.of(dec("-1.00"), dec("39.00"), dec("98.00")),
                evolution.points().stream().map(EvolutionPoint::gain).toList());
        assertEquals(dec("201.00"), evolution.points().get(2).invested());
        assertEquals(dec("149.00"), evolution.points().get(2).withdrawn());
        assertEquals(dec("98.00"), evolution.points().get(2).gain());
    }

    @Test
    void skipsASessionWhenAHeldInstrumentHasNoPrice() {
        List<Transaction> history = List.of(tx(7, TransactionType.BUY, D1, "1.000000", "100.00"),
                tx(8, TransactionType.BUY, D1, "1.000000", "100.00"));

        PortfolioEvolution evolution = EvolutionCalculator.evolve(PORTFOLIO, history,
                Map.of(7L, Map.of(D1, dec("100"), D2, dec("110")), 8L, Map.of(D1, dec("100"))));

        assertEquals(1, evolution.points().size());
        assertEquals(List.of(D2), evolution.skippedDates());
    }

    @Test
    void splitsTheGainByInstrumentCountingTransfers() {
        List<Transaction> history = List.of(tx(7, TransactionType.BUY, D1, "2.000000", "200.00"),
                tx(7, TransactionType.TRANSFER_OUT, D2, "2.000000", "240.00"),
                tx(8, TransactionType.TRANSFER_IN, D2, "2.400000", "240.00"));

        List<InstrumentEvolution> result = EvolutionCalculator.byInstrument(history,
                Map.of(7L, Map.of(D1, dec("100"), D2, dec("120")), 8L, Map.of(D2, dec("100"), D3, dec("110"))));

        // El helper pone 1,00 de comisión en cada operación
        assertEquals(dec("38.00"), result.get(0).points().get(1).gain());
        assertEquals(dec("18.91"), result.get(0).points().get(1).returnPercent());
        assertEquals(8L, result.get(1).instrumentId());
        assertEquals(dec("23.00"), result.get(1).points().get(1).gain());
    }

    @Test
    void anEmptyHistoryHasNoPoints() {
        assertEquals(0, EvolutionCalculator.evolve(PORTFOLIO, List.of(), Map.of()).points().size());
    }
}
