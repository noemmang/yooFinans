package com.noemmang.yoofinans.analytics.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

// Cartera al cierre de una sesión: dinero aportado y retirado hasta entonces, valor de las posiciones y ganancia
public record EvolutionPoint(LocalDate date, BigDecimal invested, BigDecimal withdrawn, BigDecimal marketValue,
                             BigDecimal gain) {
}
