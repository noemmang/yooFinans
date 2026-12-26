package com.noemmang.yoofinans.analytics.domain;

import com.noemmang.yoofinans.marketdata.domain.MarketPrice;
import com.noemmang.yoofinans.marketdata.domain.ValidationStatus;
import com.noemmang.yoofinans.portfolio.domain.Portfolio;
import com.noemmang.yoofinans.trading.domain.Transaction;
import com.noemmang.yoofinans.trading.domain.TransactionType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Calcula el resumen de una cartera a partir de su historial; el coste de lo vendido sale de las compras más antiguas (FIFO)
public final class PortfolioSummaryCalculator {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private PortfolioSummaryCalculator() {
    }

    // Participaciones que quedan de una compra y su coste pendiente, comisión incluida
    private record Lot(BigDecimal shares, BigDecimal cost) {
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
        Map<Long, Deque<Lot>> lots = new LinkedHashMap<>();
        for (Transaction tx : chronological) {
            fees = fees.add(tx.fee());
            Deque<Lot> open = lots.computeIfAbsent(tx.instrumentId(), id -> new ArrayDeque<>());
            if (tx.type() == TransactionType.BUY) {
                BigDecimal paid = tx.grossAmount().add(tx.fee());
                invested = invested.add(paid);
                open.addLast(new Lot(tx.shares(), paid));
            } else {
                BigDecimal proceeds = tx.grossAmount().subtract(tx.fee());
                withdrawn = withdrawn.add(proceeds);
                realized = realized.add(proceeds.subtract(consume(open, tx.shares())));
            }
        }

        BigDecimal marketValue = money(BigDecimal.ZERO);
        BigDecimal costBasis = money(BigDecimal.ZERO);
        List<PositionSummary> valued = new ArrayList<>();
        for (Map.Entry<Long, Deque<Lot>> entry : lots.entrySet()) {
            if (entry.getValue().isEmpty()) {
                continue;
            }
            Quote quote = quotes.get(entry.getKey());
            BigDecimal shares = entry.getValue().stream().map(Lot::shares).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal cost = entry.getValue().stream().map(Lot::cost).reduce(money(BigDecimal.ZERO), BigDecimal::add);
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

    // Retira participaciones de las compras más antiguas y devuelve su coste; al partir una compra, lo no vendido conserva el resto exacto
    private static BigDecimal consume(Deque<Lot> open, BigDecimal shares) {
        BigDecimal pending = shares;
        BigDecimal cost = money(BigDecimal.ZERO);
        while (pending.signum() > 0) {
            Lot lot = open.pollFirst();
            if (lot == null) {
                throw new IllegalStateException("The history sells more shares than it bought");
            }
            if (lot.shares().compareTo(pending) <= 0) {
                cost = cost.add(lot.cost());
                pending = pending.subtract(lot.shares());
            } else {
                BigDecimal part = lot.cost().multiply(pending).divide(lot.shares(), 2, RoundingMode.HALF_UP);
                open.addFirst(new Lot(lot.shares().subtract(pending), lot.cost().subtract(part)));
                cost = cost.add(part);
                pending = BigDecimal.ZERO;
            }
        }
        return cost;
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
