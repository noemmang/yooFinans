package com.noemmang.yoofinans.analytics.domain;

import com.noemmang.yoofinans.portfolio.domain.Portfolio;
import com.noemmang.yoofinans.trading.domain.Transaction;
import com.noemmang.yoofinans.trading.domain.TransactionType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.Collectors;

// Reconstruye el valor y la ganancia sesión a sesión desde el historial y los cierres guardados
public final class EvolutionCalculator {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private EvolutionCalculator() {
    }

    // Recibe la cartera, el historial de la más antigua a la más reciente y los cierres por instrumento y fecha
    // Devuelve un punto por sesión desde la primera operación; si falta el precio de una posición, esa sesión se omite
    public static PortfolioEvolution evolve(Portfolio portfolio, List<Transaction> chronological,
                                            Map<Long, Map<LocalDate, BigDecimal>> closes) {
        TreeSet<LocalDate> dates = new TreeSet<>();
        if (!chronological.isEmpty()) {
            LocalDate first = chronological.get(0).executionDate();
            closes.values().forEach(series -> series.keySet().stream()
                    .filter(date -> !date.isBefore(first))
                    .forEach(dates::add));
        }

        List<EvolutionPoint> points = new ArrayList<>();
        List<LocalDate> skipped = new ArrayList<>();
        Map<Long, BigDecimal> shares = new HashMap<>();
        BigDecimal invested = BigDecimal.ZERO.setScale(2);
        BigDecimal withdrawn = BigDecimal.ZERO.setScale(2);
        int next = 0;
        for (LocalDate date : dates) {
            // Aplica las operaciones ejecutadas hasta esta sesión
            while (next < chronological.size() && !chronological.get(next).executionDate().isAfter(date)) {
                Transaction tx = chronological.get(next++);
                // Un traspaso mueve participaciones, pero no aporta ni retira dinero
                if (tx.type() == TransactionType.BUY) {
                    invested = invested.add(tx.grossAmount().add(tx.fee()));
                } else if (tx.type() == TransactionType.SELL) {
                    withdrawn = withdrawn.add(tx.grossAmount().subtract(tx.fee()));
                }
                shares.merge(tx.instrumentId(), tx.type().addsShares() ? tx.shares() : tx.shares().negate(),
                        BigDecimal::add);
            }
            BigDecimal value = value(shares, closes, date);
            if (value == null) {
                skipped.add(date);
            } else {
                points.add(new EvolutionPoint(date, invested, withdrawn, value, value.add(withdrawn).subtract(invested)));
            }
        }
        return new PortfolioEvolution(portfolio.currency(), points, skipped);
    }

    // Una serie por instrumento, en el orden en que entraron en la cartera, con sus ventas y traspasos
    // Un traspaso es salida de dinero del origen y entrada en el destino, así que las ganancias suman la de la cartera
    public static List<InstrumentEvolution> byInstrument(List<Transaction> chronological,
                                                         Map<Long, Map<LocalDate, BigDecimal>> closes) {
        return chronological.stream()
                .collect(Collectors.groupingBy(Transaction::instrumentId, LinkedHashMap::new, Collectors.toList()))
                .entrySet().stream()
                .map(entry -> instrument(entry.getKey(), entry.getValue(),
                        closes.getOrDefault(entry.getKey(), Map.of())))
                .toList();
    }

    private static InstrumentEvolution instrument(Long instrumentId, List<Transaction> history,
                                                  Map<LocalDate, BigDecimal> closes) {
        LocalDate first = history.get(0).executionDate();
        List<InstrumentEvolution.Point> points = new ArrayList<>();
        BigDecimal shares = BigDecimal.ZERO;
        BigDecimal in = BigDecimal.ZERO.setScale(2);
        BigDecimal out = BigDecimal.ZERO.setScale(2);
        int next = 0;
        for (LocalDate date : new TreeSet<>(closes.keySet()).tailSet(first)) {
            while (next < history.size() && !history.get(next).executionDate().isAfter(date)) {
                Transaction tx = history.get(next++);
                if (tx.type().addsShares()) {
                    in = in.add(tx.grossAmount().add(tx.fee()));
                    shares = shares.add(tx.shares());
                } else {
                    out = out.add(tx.grossAmount().subtract(tx.fee()));
                    shares = shares.subtract(tx.shares());
                }
            }
            BigDecimal value = shares.multiply(closes.get(date)).setScale(2, RoundingMode.HALF_UP);
            BigDecimal gain = value.add(out).subtract(in);
            points.add(new InstrumentEvolution.Point(date, gain,
                    gain.multiply(HUNDRED).divide(in, 2, RoundingMode.HALF_UP)));
        }
        return new InstrumentEvolution(instrumentId, points);
    }

    // Valor de las posiciones a los cierres de esa fecha (a céntimos por instrumento), o null si falta algún precio
    private static BigDecimal value(Map<Long, BigDecimal> shares, Map<Long, Map<LocalDate, BigDecimal>> closes,
                                    LocalDate date) {
        BigDecimal total = BigDecimal.ZERO.setScale(2);
        for (Map.Entry<Long, BigDecimal> position : shares.entrySet()) {
            if (position.getValue().signum() == 0) {
                continue;
            }
            BigDecimal close = closes.getOrDefault(position.getKey(), Map.of()).get(date);
            if (close == null) {
                return null;
            }
            total = total.add(position.getValue().multiply(close).setScale(2, RoundingMode.HALF_UP));
        }
        return total;
    }
}
