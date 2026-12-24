package com.noemmang.yoofinans.alerts.domain;

import com.noemmang.yoofinans.marketdata.domain.MarketPrice;
import com.noemmang.yoofinans.marketdata.domain.ValidationStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

// Alerta de precio de un usuario; vigila los cierres desde watchFrom y salta una sola vez
// triggeredDate y triggeredPrice son null mientras no haya saltado; seen indica que el usuario ya vio el aviso
public record PriceAlert(Long id, Long userId, Long instrumentId, AlertDirection direction, BigDecimal targetPrice,
                         LocalDate watchFrom, LocalDate triggeredDate, BigDecimal triggeredPrice, boolean seen) {

    // Alerta nueva, todavía sin saltar
    public static PriceAlert watch(Long userId, Long instrumentId, AlertDirection direction, BigDecimal targetPrice,
                                   LocalDate watchFrom) {
        return new PriceAlert(null, userId, instrumentId, direction, targetPrice, watchFrom, null, null, false);
    }

    // Recibe precios ordenados por fecha y devuelve el primero que cumple el objetivo; los sospechosos no cuentan
    public Optional<MarketPrice> firstMatch(List<MarketPrice> prices) {
        return prices.stream()
                .filter(price -> price.validationStatus() != ValidationStatus.SUSPECT)
                .filter(price -> !price.priceDate().isBefore(watchFrom))
                .filter(price -> reaches(price.closePrice()))
                .findFirst();
    }

    // La misma alerta marcada como saltada con ese precio
    public PriceAlert triggeredBy(MarketPrice price) {
        return new PriceAlert(id, userId, instrumentId, direction, targetPrice, watchFrom, price.priceDate(),
                price.closePrice(), seen);
    }

    private boolean reaches(BigDecimal close) {
        int comparison = close.compareTo(targetPrice);
        return direction == AlertDirection.ABOVE ? comparison >= 0 : comparison <= 0;
    }
}
