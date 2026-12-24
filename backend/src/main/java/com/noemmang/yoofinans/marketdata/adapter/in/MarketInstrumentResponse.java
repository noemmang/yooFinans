package com.noemmang.yoofinans.marketdata.adapter.in;

import com.noemmang.yoofinans.instruments.domain.Instrument;
import com.noemmang.yoofinans.instruments.domain.InstrumentType;
import com.noemmang.yoofinans.marketdata.application.MarketOverviewService.Quote;
import com.noemmang.yoofinans.marketdata.domain.PriceTrend;
import java.math.BigDecimal;
import java.time.LocalDate;

// Fila JSON del mercado: datos del instrumento y su tendencia (campos de precio a null si aún no tiene)
public record MarketInstrumentResponse(Long instrumentId, String ticker, String name, String isin,
                                       InstrumentType instrumentType, String trackedIndex, String exchangeMic,
                                       String issuer, String currency, LocalDate lastDate, BigDecimal lastClose,
                                       BigDecimal dayChange, BigDecimal monthChange, BigDecimal quarterChange) {

    // Convierte el resultado del caso de uso en su respuesta de API
    public static MarketInstrumentResponse from(Quote quote) {
        Instrument instrument = quote.instrument();
        PriceTrend trend = quote.trend();
        return new MarketInstrumentResponse(instrument.getId(), instrument.getTicker(), instrument.getName(),
                instrument.getIsin(), instrument.getInstrumentType(), instrument.getTrackedIndex(),
                instrument.getExchangeMic(), instrument.getIssuer(), instrument.getCurrency(),
                trend == null ? null : trend.date(), trend == null ? null : trend.closePrice(),
                trend == null ? null : trend.dayChange(), trend == null ? null : trend.monthChange(),
                trend == null ? null : trend.quarterChange());
    }
}
