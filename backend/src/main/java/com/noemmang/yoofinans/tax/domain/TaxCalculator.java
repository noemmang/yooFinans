package com.noemmang.yoofinans.tax.domain;

import com.noemmang.yoofinans.instruments.domain.InstrumentType;
import com.noemmang.yoofinans.trading.domain.Transaction;
import com.noemmang.yoofinans.trading.domain.TransferredLots;
import com.noemmang.yoofinans.trading.domain.TransferredLots.Portion;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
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

    // Lo que queda de una compra o de una entrada por traspaso
    // acquired manda en FIFO, entered (cuándo entró en ese fondo) en la recompra y position es su orden en el historial
    private static final class Lot {
        private final LocalDate acquired;
        private final LocalDate entered;
        private final int position;
        private final BigDecimal initialShares;
        private final BigDecimal initialCost;
        private BigDecimal shares;
        private BigDecimal cost;
        private BigDecimal blockedShares;
        private BigDecimal deferred;

        private Lot(LocalDate acquired, LocalDate entered, int position, BigDecimal shares, BigDecimal cost) {
            this.acquired = acquired;
            this.entered = entered;
            this.position = position;
            this.initialShares = shares;
            this.initialCost = cost;
            reset();
        }

        private void reset() {
            shares = initialShares;
            cost = initialCost;
            blockedShares = BigDecimal.ZERO;
            deferred = money(BigDecimal.ZERO);
        }
    }

    // Recibe la divisa, el historial de la más antigua a la más reciente, los instrumentos y la fecha de hoy
    // Devuelve la estimación por ejercicio; lanza IllegalStateException si se vende más de lo comprado
    public static TaxReport estimate(String currency, List<Transaction> chronological,
                                     Map<Long, Security> securities, LocalDate today) {
        // Todas las compras se crean antes porque una posterior a la venta también puede aplazar su pérdida
        Map<String, List<Lot>> lots = new HashMap<>();
        Map<Integer, List<Lot>> created = buildLots(chronological, securities, lots);
        lots.values().stream().flatMap(List::stream).forEach(Lot::reset);
        Map<Integer, List<TaxReport.Sale>> sales = new TreeMap<>();
        Map<Long, List<Portion>> moved = new HashMap<>();
        for (int position = 0; position < chronological.size(); position++) {
            Transaction tx = chronological.get(position);
            Security security = securities.get(tx.instrumentId());
            List<Lot> open = lots.getOrDefault(security.isin(), List.of());
            switch (tx.type()) {
                case BUY -> {
                }
                case SELL -> sales.computeIfAbsent(tx.executionDate().getYear(), year -> new ArrayList<>())
                        .add(sale(tx, security, open, position, today));
                // Un traspaso no es una venta a efectos fiscales: coste, fecha y pérdida aplazada pasan al destino
                case TRANSFER_OUT -> moved.put(tx.id(), consume(open, tx.shares(), position));
                case TRANSFER_IN -> receive(created.get(position),
                        TransferredLots.convert(moved.remove(tx.sourceTransactionId()), tx.shares()));
            }
        }
        BigDecimal stillDeferred = lots.values().stream().flatMap(List::stream).map(lot -> lot.deferred)
                .reduce(money(BigDecimal.ZERO), BigDecimal::add);
        return new TaxReport(currency, stillDeferred, years(sales, today));
    }

    // Primera pasada, solo FIFO: crea las compras de cada ISIN, incluidas las que llegan por traspaso
    private static Map<Integer, List<Lot>> buildLots(List<Transaction> chronological, Map<Long, Security> securities,
                                                     Map<String, List<Lot>> lots) {
        Map<Integer, List<Lot>> created = new HashMap<>();
        Map<Long, List<Portion>> moved = new HashMap<>();
        for (int position = 0; position < chronological.size(); position++) {
            Transaction tx = chronological.get(position);
            List<Lot> open = lots.computeIfAbsent(securities.get(tx.instrumentId()).isin(), isin -> new ArrayList<>());
            List<Lot> added = new ArrayList<>();
            switch (tx.type()) {
                case BUY -> added.add(new Lot(tx.executionDate(), tx.executionDate(), position, tx.shares(),
                        tx.grossAmount().add(tx.fee())));
                case SELL -> consume(open, tx.shares(), position);
                case TRANSFER_OUT -> moved.put(tx.id(), consume(open, tx.shares(), position));
                case TRANSFER_IN -> {
                    for (Portion portion : TransferredLots.convert(moved.remove(tx.sourceTransactionId()),
                            tx.shares())) {
                        added.add(new Lot(portion.acquired(), tx.executionDate(), position, portion.shares(),
                                portion.cost()));
                    }
                }
            }
            open.addAll(added);
            open.sort(Comparator.comparing((Lot lot) -> lot.acquired).thenComparingInt(lot -> lot.position));
            created.put(position, added);
        }
        return created;
    }

    // Suma a las compras del destino la pérdida aplazada que traían del origen
    private static void receive(List<Lot> targets, List<Portion> portions) {
        for (int i = 0; i < targets.size(); i++) {
            Lot lot = targets.get(i);
            lot.blockedShares = lot.blockedShares.add(portions.get(i).blockedShares()).min(lot.shares);
            lot.deferred = lot.deferred.add(portions.get(i).deferred());
        }
    }

    // Calcula el resultado de una venta y aplaza la pérdida en proporción a las participaciones recompradas
    private static TaxReport.Sale sale(Transaction tx, Security security, List<Lot> lots, int position,
                                       LocalDate today) {
        BigDecimal proceeds = tx.grossAmount().subtract(tx.fee());
        BigDecimal cost = money(BigDecimal.ZERO);
        BigDecimal recovered = money(BigDecimal.ZERO);
        for (Portion portion : consume(lots, tx.shares(), position)) {
            cost = cost.add(portion.cost());
            recovered = recovered.add(portion.deferred());
        }
        BigDecimal result = proceeds.subtract(cost);
        // Dos meses para valores cotizados (ETF) y un año para el resto
        int months = security.type() == InstrumentType.ETF ? 2 : 12;
        BigDecimal deferred = money(BigDecimal.ZERO);
        BigDecimal computable = result.subtract(recovered);
        if (result.signum() < 0) {
            BigDecimal loss = result.negate().add(recovered);
            deferred = defer(lots, tx.executionDate(), months, tx.shares(), loss);
            computable = deferred.subtract(loss);
        }
        boolean provisional = result.signum() < 0 && !tx.executionDate().plusMonths(months).isBefore(today);
        return new TaxReport.Sale(tx.executionDate(), tx.instrumentId(), security.ticker(), security.name(),
                tx.shares(), proceeds, cost, result, deferred, recovered, computable, provisional);
    }

    // Retira participaciones de las compras más antiguas ya hechas (FIFO) con su coste y su pérdida aplazada
    private static List<Portion> consume(List<Lot> lots, BigDecimal shares, int position) {
        BigDecimal pending = shares;
        List<Portion> portions = new ArrayList<>();
        for (Lot lot : lots) {
            BigDecimal taken = pending.min(lot.shares);
            if (lot.position > position || taken.signum() == 0) {
                continue;
            }
            BigDecimal part = share(lot.cost, taken, lot.shares);
            lot.cost = lot.cost.subtract(part);
            lot.shares = lot.shares.subtract(taken);
            BigDecimal blocked = taken.min(lot.blockedShares);
            BigDecimal released = money(BigDecimal.ZERO);
            if (blocked.signum() > 0) {
                released = share(lot.deferred, blocked, lot.blockedShares);
                lot.deferred = lot.deferred.subtract(released);
                lot.blockedShares = lot.blockedShares.subtract(blocked);
            }
            portions.add(new Portion(lot.acquired, taken, part, blocked, released));
            pending = pending.subtract(taken);
            if (pending.signum() == 0) {
                return portions;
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
            if (lot.entered.isBefore(from) || lot.entered.isAfter(to)) {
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
