package com.noemmang.yoofinans.marketdata.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

// Último cierre válido y su variación en % frente a la sesión anterior, un mes y tres meses antes; null si no hay referencia
public record PriceTrend(LocalDate date, BigDecimal closePrice, BigDecimal dayChange, BigDecimal monthChange,
                         BigDecimal quarterChange) {

    // Días de margen que puede tener la referencia antes de considerar que hay un hueco en el histórico
    private static final long MAX_GAP_DAYS = 7;
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    // Recibe precios ordenados por fecha; ignora los SUSPECT y devuelve vacío si no queda ninguno
    public static Optional<PriceTrend> of(List<MarketPrice> prices) {
        List<MarketPrice> valid = prices.stream()
                .filter(price -> price.validationStatus() == ValidationStatus.VALID)
                .toList();
        if (valid.isEmpty()) {
            return Optional.empty();
        }
        MarketPrice last = valid.getLast();
        return Optional.of(new PriceTrend(last.priceDate(), last.closePrice(),
                change(valid, last, last.priceDate().minusDays(1)),
                change(valid, last, last.priceDate().minusMonths(1)),
                change(valid, last, last.priceDate().minusMonths(3))));
    }

    // Variación respecto al último cierre en la fecha objetivo o antes; null si no existe o queda demasiado lejos
    private static BigDecimal change(List<MarketPrice> prices, MarketPrice last, LocalDate target) {
        for (int i = prices.size() - 1; i >= 0; i--) {
            MarketPrice reference = prices.get(i);
            if (!reference.priceDate().isAfter(target)) {
                if (ChronoUnit.DAYS.between(reference.priceDate(), target) > MAX_GAP_DAYS) {
                    return null;
                }
                return last.closePrice().subtract(reference.closePrice()).multiply(HUNDRED)
                        .divide(reference.closePrice(), 2, RoundingMode.HALF_UP);
            }
        }
        return null;
    }
}
