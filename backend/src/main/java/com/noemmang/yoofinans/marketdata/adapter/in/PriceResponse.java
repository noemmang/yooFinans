package com.noemmang.yoofinans.marketdata.adapter.in;

import com.noemmang.yoofinans.marketdata.domain.MarketPrice;
import com.noemmang.yoofinans.marketdata.domain.ValidationStatus;
import java.math.BigDecimal;
import java.time.LocalDate;

// Representación JSON de un cierre diario; no expone ids internos ni la fuente
public record PriceResponse(LocalDate date, BigDecimal closePrice, String currency,
                            ValidationStatus validationStatus) {

    // Convierte un precio de dominio en su respuesta de API
    public static PriceResponse from(MarketPrice price) {
        return new PriceResponse(price.priceDate(), price.closePrice(), price.currency(), price.validationStatus());
    }
}
