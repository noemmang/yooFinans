package com.noemmang.yoofinans.instruments.adapter.in;

import com.noemmang.yoofinans.instruments.domain.Instrument;
import com.noemmang.yoofinans.instruments.domain.InstrumentType;
import java.time.Instant;
import java.time.LocalTime;

// Representación JSON de un instrumento; desacopla la API de la entidad
public record InstrumentResponse(
        Long id,
        String name,
        String isin,
        String ticker,
        InstrumentType instrumentType,
        String trackedIndex,
        String exchangeMic,
        String currency,
        String issuer,
        Instant createdAt,
        LocalTime orderCutoff) {

    // Convierte la entidad en su respuesta de API
    public static InstrumentResponse from(Instrument instrument) {
        return new InstrumentResponse(
                instrument.getId(),
                instrument.getName(),
                instrument.getIsin(),
                instrument.getTicker(),
                instrument.getInstrumentType(),
                instrument.getTrackedIndex(),
                instrument.getExchangeMic(),
                instrument.getCurrency(),
                instrument.getIssuer(),
                instrument.getCreatedAt(),
                instrument.getOrderCutoff());
    }
}