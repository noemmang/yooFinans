package com.noemmang.yoofinans.analytics.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

// Valoración de una posición: coste FIFO, valor al último cierre guardado, ganancia no realizada y peso sobre el patrimonio (%)
public record PositionSummary(Long instrumentId, String ticker, String name, BigDecimal shares, BigDecimal price,
                              LocalDate priceDate, boolean priceSuspect, BigDecimal marketValue, BigDecimal costBasis,
                              BigDecimal unrealizedGain, BigDecimal weightPercent) {
}
