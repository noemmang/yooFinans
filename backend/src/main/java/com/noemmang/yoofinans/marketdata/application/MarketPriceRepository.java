package com.noemmang.yoofinans.marketdata.application;

import com.noemmang.yoofinans.marketdata.domain.MarketPrice;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

// Puerto de persistencia de precios; solo devuelve los precios vigentes (los sustituidos por una corrección se conservan aparte)
public interface MarketPriceRepository {

    // Devuelve los cierres vigentes ya guardados de un instrumento, por fecha
    Map<LocalDate, BigDecimal> findClosesByInstrumentId(Long instrumentId);

    // Devuelve los precios vigentes de un instrumento entre dos fechas (ambas incluidas), ordenados por fecha
    List<MarketPrice> findByInstrumentIdBetween(Long instrumentId, LocalDate from, LocalDate to);

    // Guarda precios de fechas nuevas; nunca modifica los existentes
    void saveAll(List<MarketPrice> prices);

    // Guarda cada corrección como precio vigente y conserva como sustituido el que había para la misma fecha y fuente, sin borrarlo
    void saveCorrections(List<MarketPrice> corrections);
}
