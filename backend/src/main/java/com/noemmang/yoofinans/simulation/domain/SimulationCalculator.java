package com.noemmang.yoofinans.simulation.domain;

import com.noemmang.yoofinans.portfolio.domain.FeeSchedule;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;

// Simulación histórica de aportaciones periódicas con precios guardados
public final class SimulationCalculator {

    // Días naturales entre sesiones a partir de los cuales se considera que falta histórico
    private static final long MAX_GAP_DAYS = 7;
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    // Total pagado (comisiones incluidas) y valor de la cartera el día de cada aportación
    public record Point(LocalDate date, BigDecimal paid, BigDecimal value) {
    }

    public record Position(Long instrumentId, BigDecimal shares, BigDecimal value) {
    }

    public record Result(LocalDate startDate, LocalDate endDate, BigDecimal invested, BigDecimal fees,
                         BigDecimal value, BigDecimal gain, BigDecimal returnPercent,
                         List<Position> positions, List<Point> points) {
    }

    private SimulationCalculator() {
    }

    // Recibe importe por aportación, frecuencia, reparto (% por instrumento), comisión y cierres por sesión común
    // Aporta en la primera sesión de cada periodo (día, semana, mes, trimestre o año)
    public static Result simulate(BigDecimal amount, ContributionFrequency frequency,
                                  Map<Long, BigDecimal> percents, FeeSchedule fee,
                                  SortedMap<LocalDate, Map<Long, BigDecimal>> closes) {
        if (percents.values().stream().anyMatch(p -> p.signum() <= 0)
                || percents.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add).compareTo(HUNDRED) != 0) {
            throw new SimulationException("INVALID_SIMULATION");
        }
        if (closes.isEmpty()) {
            throw new SimulationException("NO_PRICE_AVAILABLE");
        }
        Map<Long, BigDecimal> parts = split(amount, percents);
        Map<Long, BigDecimal> shares = new LinkedHashMap<>();
        List<Point> points = new ArrayList<>();
        BigDecimal invested = BigDecimal.ZERO;
        BigDecimal fees = BigDecimal.ZERO;
        LocalDate previous = null;
        for (var session : closes.entrySet()) {
            LocalDate date = session.getKey();
            if (previous != null && ChronoUnit.DAYS.between(previous, date) > MAX_GAP_DAYS) {
                throw new SimulationException("HISTORY_HAS_GAPS");
            }
            if (previous == null || !frequency.periodStart(previous).equals(frequency.periodStart(date))) {
                for (var part : parts.entrySet()) {
                    BigDecimal bought = part.getValue()
                            .divide(session.getValue().get(part.getKey()), 6, RoundingMode.DOWN);
                    shares.merge(part.getKey(), bought, BigDecimal::add);
                    fees = fees.add(fee.buyFee(part.getValue()));
                }
                invested = invested.add(amount);
                points.add(new Point(date, invested.add(fees), total(value(shares, session.getValue()))));
            }
            previous = date;
        }
        List<Position> positions = value(shares, closes.get(previous));
        BigDecimal value = total(positions);
        BigDecimal paid = invested.add(fees);
        BigDecimal gain = value.subtract(paid);
        return new Result(closes.firstKey(), previous, invested, fees, value, gain,
                gain.multiply(HUNDRED).divide(paid, 2, RoundingMode.HALF_UP), positions, points);
    }

    // Reparte el importe a céntimos; el último instrumento recibe el resto para no perder ninguno
    private static Map<Long, BigDecimal> split(BigDecimal amount, Map<Long, BigDecimal> percents) {
        Map<Long, BigDecimal> parts = new LinkedHashMap<>();
        BigDecimal remaining = amount;
        int left = percents.size();
        for (var entry : percents.entrySet()) {
            BigDecimal part = --left == 0 ? remaining
                    : amount.multiply(entry.getValue()).divide(HUNDRED, 2, RoundingMode.DOWN);
            parts.put(entry.getKey(), part);
            remaining = remaining.subtract(part);
        }
        return parts;
    }

    private static List<Position> value(Map<Long, BigDecimal> shares, Map<Long, BigDecimal> prices) {
        return shares.entrySet().stream()
                .map(e -> new Position(e.getKey(), e.getValue(),
                        e.getValue().multiply(prices.get(e.getKey())).setScale(2, RoundingMode.HALF_UP)))
                .toList();
    }

    private static BigDecimal total(List<Position> positions) {
        return positions.stream().map(Position::value).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
