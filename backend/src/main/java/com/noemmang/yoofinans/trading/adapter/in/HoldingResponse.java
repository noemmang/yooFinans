package com.noemmang.yoofinans.trading.adapter.in;

import com.noemmang.yoofinans.trading.domain.Holding;
import java.math.BigDecimal;

// Posición de una cartera en un instrumento para la API
public record HoldingResponse(Long instrumentId, BigDecimal shares) {

    // Convierte una posición de dominio en su respuesta
    static HoldingResponse from(Holding holding) {
        return new HoldingResponse(holding.instrumentId(), holding.shares());
    }
}
