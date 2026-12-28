package com.noemmang.yoofinans.analytics.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

// Cómo va un instrumento dentro de la cartera: ganancia y rentabilidad sobre lo puesto en él, sesión a sesión
public record InstrumentEvolution(Long instrumentId, List<Point> points) {

    public record Point(LocalDate date, BigDecimal gain, BigDecimal returnPercent) {
    }
}
