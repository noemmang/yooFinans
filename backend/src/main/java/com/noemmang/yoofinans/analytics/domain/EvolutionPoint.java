package com.noemmang.yoofinans.analytics.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

// Patrimonio de una cartera al cierre de una sesión; gain es totalValue menos el saldo inicial
public record EvolutionPoint(LocalDate date, BigDecimal cash, BigDecimal marketValue, BigDecimal totalValue,
                             BigDecimal gain) {
}
