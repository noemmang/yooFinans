package com.noemmang.yoofinans.analytics.domain;

import com.noemmang.yoofinans.marketdata.domain.MarketPrice;
import com.noemmang.yoofinans.marketdata.domain.ValidationStatus;
import com.noemmang.yoofinans.portfolio.domain.Portfolio;
import com.noemmang.yoofinans.trading.domain.Transaction;
import com.noemmang.yoofinans.trading.domain.TransferredLots;
import com.noemmang.yoofinans.trading.domain.TransferredLots.Portion;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Calcula el resumen de una cartera a partir de su historial; el coste de lo vendido sale de las compras más antiguas (FIFO)
public final class PortfolioSummaryCalculator {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private PortfolioSummaryCalculator() {
    }

    // Datos con los que se muestra un instrumento y su último cierre
    public record Quote(String ticker, String name, MarketPrice price) {
    }

    // Recibe la cartera, el historial de la más antigua a la más reciente y el último cierre de cada instrumento con posición
    // Devuelve el resumen; lanza IllegalStateException si se vende más de lo comprado y NullPointerException si falta una cotización
    public static PortfolioSummary summarize(Portfolio portfolio, List<Transaction> chronological,
                                             Map<Long, Quote> quotes) {
        BigDecimal realized = money(BigDecimal.ZERO);
        BigDecimal fees = money(BigDecimal.ZERO);
        BigDecimal invested = money(BigDecimal.ZERO);
        BigDecimal withdrawn = money(BigDecimal.ZERO);
        Map<Long, List<Portion>> lots = new LinkedHashMap<>();
        // Compras que salen de un fondo por traspaso, a la espera de su entrada en el destino
        Map<Long, List<Portion>> moved = new HashMap<>();
        for (Transaction tx : chronological) {
            fees = fees.add(tx.fee());
            List<Portion> open = lots.computeIfAbsent(tx.instrumentId(), id -> new ArrayList<>());
            switch (tx.type()) {
                case BUY -> {
                    BigDecimal paid = tx.grossAmount().add(tx.fee());
                    invested = invested.add(paid);
                    add(open, List.of(portion(tx.executionDate(), tx.shares(), paid)));
                }
                case SELL -> {
                    BigDecimal proceeds = tx.grossAmount().subtract(tx.fee());
                    withdrawn = withdrawn.add(proceeds);
                    BigDecimal cost = consume(open, tx.shares()).stream().map(Portion::cost)
                            .reduce(money(BigDecimal.ZERO), BigDecimal::add);
                    realized = realized.add(proceeds.subtract(cost));
                }
                // El traspaso no realiza ganancia: el coste viaja al fondo de destino
                case TRANSFER_OUT -> moved.put(tx.id(), consume(open, tx.shares()));
                case TRANSFER_IN ->
                        add(open, TransferredLots.convert(moved.remove(tx.sourceTransactionId()), tx.shares()));
            }
        }
        BigDecimal marketValue = money(BigDecimal.ZERO);
        BigDecimal costBasis = money(BigDecimal.ZERO);
        List<PositionSummary> valued = new ArrayList<>();
        for (Map.Entry<Long, List<Portion>> entry : lots.entrySet()) {
            if (entry.getValue().isEmpty()) {
                continue;
            }
            Quote quote = quotes.get(entry.getKey());
            BigDecimal shares = entry.getValue().stream().map(Portion::shares).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal cost = entry.getValue().stream().map(Portion::cost).reduce(money(BigDecimal.ZERO), BigDecimal::add);
            BigDecimal value = money(shares.multiply(quote.price().closePrice()));
            marketValue = marketValue.add(value);
            costBasis = costBasis.add(cost);
            valued.add(new PositionSummary(entry.getKey(), quote.ticker(), quote.name(), shares,
                    quote.price().closePrice(), quote.price().priceDate(),
                    quote.price().validationStatus() == ValidationStatus.SUSPECT, value, cost, value.subtract(cost),
                    null, null, null));
        }

        BigDecimal total = marketValue;
        BigDecimal totalCost = costBasis;
        List<PositionSummary> positions = valued.stream()
                .map(p -> new PositionSummary(p.instrumentId(), p.ticker(), p.name(), p.shares(), p.price(),
                        p.priceDate(), p.priceSuspect(), p.marketValue(), p.costBasis(), p.unrealizedGain(),
                        percent(p.marketValue(), total), percent(p.costBasis(), totalCost),
                        percent(p.unrealizedGain(), p.costBasis())))
                .toList();
        BigDecimal gain = marketValue.add(withdrawn).subtract(invested);
        return new PortfolioSummary(portfolio.currency(), invested, withdrawn, marketValue, costBasis,
                marketValue.subtract(costBasis), realized, gain, percent(gain, invested), fees, positions,
                // Peso de la ganancia sobre aportado más ganancia; una pérdida, negativa, sobre lo aportado
                percent(gain, gain.signum() > 0 ? invested.add(gain) : invested));
    }

    private static Portion portion(LocalDate acquired, BigDecimal shares, BigDecimal cost) {
        return new Portion(acquired, shares, cost, BigDecimal.ZERO, BigDecimal.ZERO);
    }

    // Añade compras y las deja ordenadas por fecha de adquisición, que es lo que manda en FIFO
    private static void add(List<Portion> open, List<Portion> added) {
        open.addAll(added);
        open.sort(Comparator.comparing(Portion::acquired));
    }

    // Retira participaciones de las compras más antiguas; al partir una compra, lo no vendido conserva el resto exacto
    private static List<Portion> consume(List<Portion> open, BigDecimal shares) {
        BigDecimal pending = shares;
        List<Portion> taken = new ArrayList<>();
        while (pending.signum() > 0) {
            if (open.isEmpty()) {
                throw new IllegalStateException("The history sells more shares than it bought");
            }
            Portion lot = open.removeFirst();
            if (lot.shares().compareTo(pending) <= 0) {
                taken.add(lot);
                pending = pending.subtract(lot.shares());
            } else {
                BigDecimal part = lot.cost().multiply(pending).divide(lot.shares(), 2, RoundingMode.HALF_UP);
                open.addFirst(portion(lot.acquired(), lot.shares().subtract(pending), lot.cost().subtract(part)));
                taken.add(portion(lot.acquired(), pending, part));
                pending = BigDecimal.ZERO;
            }
        }
        return taken;
    }

    private static BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    // Porcentaje de una parte sobre un total, con 2 decimales; 0 si el total es 0
    private static BigDecimal percent(BigDecimal part, BigDecimal total) {
        return total.signum() == 0 ? money(BigDecimal.ZERO)
                : part.multiply(HUNDRED).divide(total, 2, RoundingMode.HALF_UP);
    }
}
