package com.noemmang.yoofinans.marketdata.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

// Precio de cierre de una sesión tal como lo entrega una fuente de precios
public record DailyClose(LocalDate date, BigDecimal closePrice) {
}
