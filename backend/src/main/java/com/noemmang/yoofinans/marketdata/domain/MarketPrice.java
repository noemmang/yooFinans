package com.noemmang.yoofinans.marketdata.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

// Precio de cierre ya validado de un instrumento, listo para guardarse
public record MarketPrice(Long instrumentId, LocalDate priceDate, BigDecimal closePrice, String currency,
                          String source, ValidationStatus validationStatus) {
}
