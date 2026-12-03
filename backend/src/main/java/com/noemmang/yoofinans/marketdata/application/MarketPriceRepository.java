package com.noemmang.yoofinans.marketdata.application;

import com.noemmang.yoofinans.marketdata.domain.MarketPrice;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

// Puerto de persistencia de precios
public interface MarketPriceRepository {

    // Devuelve los cierres ya guardados de un instrumento, por fecha
    Map<LocalDate, BigDecimal> findClosesByInstrumentId(Long instrumentId);

    // Devuelve los precios de un instrumento entre dos fechas (ambas incluidas), ordenados por fecha
    List<MarketPrice> findByInstrumentIdBetween(Long instrumentId, LocalDate from, LocalDate to);

    // Guarda precios nuevos; nunca modifica los existentes
    void saveAll(List<MarketPrice> prices);
}
