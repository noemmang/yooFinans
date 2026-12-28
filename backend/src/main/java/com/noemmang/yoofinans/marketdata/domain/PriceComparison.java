package com.noemmang.yoofinans.marketdata.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;
import java.util.TreeSet;

// Evolución en % de varios instrumentos desde la primera sesión en la que todos tienen precio hasta la última
// from y to son null si no comparten al menos dos fechas
public record PriceComparison(LocalDate from, LocalDate to, List<Series> series) {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    // Variación acumulada en % desde from hasta esa fecha
    public record Point(LocalDate date, BigDecimal change) {
    }

    // change es la variación de todo el periodo común; null si no hay periodo
    public record Series(Long instrumentId, BigDecimal change, List<Point> points) {
    }

    // Recibe los precios de cada instrumento en el orden en que se quieren mostrar; ignora los SUSPECT y no rellena huecos
    public static PriceComparison of(Map<Long, List<MarketPrice>> pricesByInstrument) {
        Map<Long, NavigableMap<LocalDate, BigDecimal>> closes = new LinkedHashMap<>();
        TreeSet<LocalDate> common = null;
        for (var entry : pricesByInstrument.entrySet()) {
            NavigableMap<LocalDate, BigDecimal> valid = new TreeMap<>();
            entry.getValue().stream()
                    .filter(price -> price.validationStatus() == ValidationStatus.VALID)
                    .forEach(price -> valid.put(price.priceDate(), price.closePrice()));
            closes.put(entry.getKey(), valid);
            if (common == null) {
                common = new TreeSet<>(valid.keySet());
            } else {
                common.retainAll(valid.keySet());
            }
        }
        if (common == null || common.size() < 2) {
            return new PriceComparison(null, null,
                    closes.keySet().stream().map(id -> new Series(id, null, List.of())).toList());
        }
        LocalDate from = common.first();
        LocalDate to = common.last();
        return new PriceComparison(from, to, closes.entrySet().stream()
                .map(entry -> series(entry.getKey(), entry.getValue(), from, to))
                .toList());
    }

    private static Series series(Long instrumentId, NavigableMap<LocalDate, BigDecimal> closes, LocalDate from,
                                 LocalDate to) {
        BigDecimal base = closes.get(from);
        List<Point> points = closes.subMap(from, true, to, true).entrySet().stream()
                .map(close -> new Point(close.getKey(),
                        close.getValue().subtract(base).multiply(HUNDRED).divide(base, 2, RoundingMode.HALF_UP)))
                .toList();
        return new Series(instrumentId, points.getLast().change(), points);
    }
}
