package com.noemmang.yoofinans.tax.domain;

import com.noemmang.yoofinans.instruments.domain.InstrumentType;
import com.noemmang.yoofinans.trading.domain.Transaction;
import com.noemmang.yoofinans.trading.domain.TransactionType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

// Estima el IRPF de las ventas: FIFO por ISIN, recompra de valores homogéneos y pérdidas compensables cuatro años
public final class TaxCalculator {

    private static final int CARRY_YEARS = 4;

    private TaxCalculator() {
    }

    // Datos del instrumento necesarios para agrupar y mostrar sus ventas
    public record Security(String isin, InstrumentType type, String ticker, String name) {
    }

    // Lo que queda de una compra; blockedShares son las que llevan asociada una pérdida aplazada
    private static final class Lot {
        private final LocalDate date;
        private BigDecimal shares;
        private BigDecimal cost;
        private BigDecimal blockedShares = BigDecimal.ZERO;
        private BigDecimal deferred = money(BigDecimal.ZERO);

        private Lot(LocalDate date, BigDecimal shares, BigDecimal cost) {
            this.date = date;
            this.shares = shares;
            this.cost = cost;
        }
    }

    // Coste de lo vendido y pérdida aplazada que se recupera al venderlo
    private record Consumed(BigDecimal cost, BigDecimal recovered) {
    }

    // Recibe la divisa, el historial de la más antigua a la más reciente, los instrumentos y la fecha de hoy
    // Devuelve la estimación por ejercicio; lanza IllegalStateException si se vende más de lo comprado
    public static TaxReport estimate(String currency, List<Transaction> chronological,
                                     Map<Long, Security> securities, LocalDate today) {
        // Todas las compras se cargan antes porque una posterior a la venta también puede aplazar su pérdida
        Map<String, List<Lot>> lots = new HashMap<>();
        for (Transaction tx : chronological) {
            if (tx.type() == TransactionType.BUY) {
                lots.computeIfAbsent(securities.get(tx.instrumentId()).isin(), isin -> new ArrayList<>())
                        .add(new Lot(tx.executionDate(), tx.shares(), tx.grossAmount().add(tx.fee())));
            }
        }
        Map<Integer, List<TaxReport.Sale>> sales = new TreeMap<>();
        for (Transaction tx : chronological) {
            if (tx.type() == TransactionType.SELL) {
                Security security = securities.get(tx.instrumentId());
                sales.computeIfAbsent(tx.executionDate().getYear(), year -> new ArrayList<>())
                        .add(sale(tx, security, lots.getOrDefault(security.isin(), List.of()), today));
            }
        }
        BigDecimal stillDeferred = lots.values().stream().flatMap(List::stream).map(lot -> lot.deferred)
                .reduce(money(BigDecimal.ZERO), BigDecimal::add);
        return new TaxReport(currency, stillDeferred, years(sales, today));
    }

    // Calcula el resultado de una venta y aplaza la pérdida en proporción a las participaciones recompradas
    private static TaxReport.Sale sale(Transaction tx, Security security, List<Lot> lots, LocalDate today) {
        BigDecimal proceeds = tx.grossAmount().subtract(tx.fee());
        Consumed consumed = consume(lots, tx.shares());
        BigDecimal result = proceeds.subtract(consumed.cost());
        // Dos meses para valores cotizados (ETF) y un año para el resto
        int months = security.type() == InstrumentType.ETF ? 2 : 12;
        BigDecimal deferred = money(BigDecimal.ZERO);
        BigDecimal computable = result.subtract(consumed.recovered());
        if (result.signum() < 0) {
            BigDecimal loss = result.negate().add(consumed.recovered());
            deferred = defer(lots, tx.executionDate(), months, tx.shares(), loss);
            computable = deferred.subtract(loss);
        }
        boolean provisional = result.signum() < 0 && !tx.executionDate().plusMonths(months).isBefore(today);
        return new TaxReport.Sale(tx.executionDate(), tx.instrumentId(), security.ticker(), security.name(),
                tx.shares(), proceeds, consumed.cost(), result, deferred, consumed.recovered(), computable,
                provisional);
    }

    // Retira participaciones de las compras más antiguas (FIFO) con su coste y la pérdida que tuvieran asociada
    private static Consumed consume(List<Lot> lots, BigDecimal shares) {
        BigDecimal pending = shares;
        BigDecimal cost = money(BigDecimal.ZERO);
        BigDecimal recovered = money(BigDecimal.ZERO);
        for (Lot lot : lots) {
            BigDecimal taken = pending.min(lot.shares);
            if (taken.signum() == 0) {
                continue;
            }
            BigDecimal part = share(lot.cost, taken, lot.shares);
            cost = cost.add(part);
            lot.cost = lot.cost.subtract(part);
            lot.shares = lot.shares.subtract(taken);
            BigDecimal blocked = taken.min(lot.blockedShares);
            if (blocked.signum() > 0) {
                BigDecimal released = share(lot.deferred, blocked, lot.blockedShares);
                recovered = recovered.add(released);
                lot.deferred = lot.deferred.subtract(released);
                lot.blockedShares = lot.blockedShares.subtract(blocked);
            }
            pending = pending.subtract(taken);
            if (pending.signum() == 0) {
                return new Consumed(cost, recovered);
            }
        }
        throw new IllegalStateException("The history sells more shares than it bought");
    }

    // Reparte la pérdida entre las compras de la ventana que siguen en cartera y devuelve la parte aplazada
    private static BigDecimal defer(List<Lot> lots, LocalDate saleDate, int months, BigDecimal sold, BigDecimal loss) {
        LocalDate from = saleDate.minusMonths(months);
        LocalDate to = saleDate.plusMonths(months);
        BigDecimal pendingShares = sold;
        BigDecimal pendingLoss = loss;
        for (Lot lot : lots) {
            if (lot.date.isBefore(from) || lot.date.isAfter(to)) {
                continue;
            }
            BigDecimal taken = pendingShares.min(lot.shares.subtract(lot.blockedShares));
            if (taken.signum() <= 0) {
                continue;
            }
            BigDecimal part = share(pendingLoss, taken, pendingShares);
            lot.blockedShares = lot.blockedShares.add(taken);
            lot.deferred = lot.deferred.add(part);
            pendingLoss = pendingLoss.subtract(part);
            pendingShares = pendingShares.subtract(taken);
            if (pendingShares.signum() == 0) {
                break;
            }
        }
        return loss.subtract(pendingLoss);
    }

    // Agrupa por ejercicio y compensa las pérdidas de los cuatro anteriores, empezando por la más antigua
    private static List<TaxReport.Year> years(Map<Integer, List<TaxReport.Sale>> sales, LocalDate today) {
        Deque<Map.Entry<Integer, BigDecimal>> carried = new ArrayDeque<>();
        List<TaxReport.Year> years = new ArrayList<>();
        sales.forEach((year, list) -> {
            BigDecimal gains = money(BigDecimal.ZERO);
            BigDecimal losses = money(BigDecimal.ZERO);
            for (TaxReport.Sale sale : list) {
                gains = gains.add(sale.computableResult().max(BigDecimal.ZERO));
                losses = losses.add(sale.computableResult().negate().max(BigDecimal.ZERO));
            }
            BigDecimal net = gains.subtract(losses);
            carried.removeIf(entry -> entry.getKey() < year - CARRY_YEARS);
            BigDecimal base = net.max(money(BigDecimal.ZERO));
            BigDecimal applied = money(BigDecimal.ZERO);
            while (base.signum() > 0 && !carried.isEmpty()) {
                Map.Entry<Integer, BigDecimal> oldest = carried.pollFirst();
                BigDecimal used = base.min(oldest.getValue());
                base = base.subtract(used);
                applied = applied.add(used);
                if (used.compareTo(oldest.getValue()) < 0) {
                    carried.addFirst(Map.entry(oldest.getKey(), oldest.getValue().subtract(used)));
                }
            }
            if (net.signum() < 0) {
                carried.addLast(Map.entry(year, net.negate()));
            }
            BigDecimal pending = carried.stream().filter(entry -> entry.getKey() > year - CARRY_YEARS)
                    .map(Map.Entry::getValue).reduce(money(BigDecimal.ZERO), BigDecimal::add);
            years.add(new TaxReport.Year(year, year < today.getYear(), SpanishSavingsTax.isProvisional(year),
                    gains, losses, net, applied, base, SpanishSavingsTax.tax(base), pending, List.copyOf(list)));
        });
        return years;
    }

    // Parte proporcional de un importe, a céntimos
    private static BigDecimal share(BigDecimal amount, BigDecimal part, BigDecimal whole) {
        return amount.multiply(part).divide(whole, 2, RoundingMode.HALF_UP);
    }

    private static BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}
