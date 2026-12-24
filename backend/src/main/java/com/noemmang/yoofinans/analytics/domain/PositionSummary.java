package com.noemmang.yoofinans.analytics.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

// Valoración de una posición: coste FIFO, valor al último cierre guardado, ganancia no realizada y peso en valor y en coste, y rentabilidad sobre el coste (%)
public record PositionSummary(Long instrumentId, String ticker, String name, BigDecimal shares, BigDecimal price,
                              LocalDate priceDate, boolean priceSuspect, BigDecimal marketValue, BigDecimal costBasis,
                              BigDecimal unrealizedGain, BigDecimal weightPercent,
                              BigDecimal costWeightPercent, BigDecimal returnPercent) {
}
