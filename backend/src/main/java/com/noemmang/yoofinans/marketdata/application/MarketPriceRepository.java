package com.noemmang.yoofinans.marketdata.application;

import com.noemmang.yoofinans.marketdata.domain.MarketPrice;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// Puerto de persistencia de precios; solo devuelve los precios vigentes (los sustituidos por una corrección se conservan aparte)
public interface MarketPriceRepository {

    // Devuelve los cierres vigentes ya guardados de un instrumento, por fecha
    Map<LocalDate, BigDecimal> findClosesByInstrumentId(Long instrumentId);

    // Devuelve los precios vigentes de un instrumento entre dos fechas (ambas incluidas), ordenados por fecha
    List<MarketPrice> findByInstrumentIdBetween(Long instrumentId, LocalDate from, LocalDate to);

    // Devuelve el precio vigente de la sesión más reciente de un instrumento, o vacío si no hay ninguno
    Optional<MarketPrice> findLatestByInstrumentId(Long instrumentId);

    // Devuelve el precio vigente de un instrumento en una fecha exacta, o vacío si ese día no hay precio (no se rellenan huecos)
    Optional<MarketPrice> findByInstrumentIdAndPriceDate(Long instrumentId, LocalDate priceDate);

    // Guarda precios de fechas nuevas; nunca modifica los existentes
    void saveAll(List<MarketPrice> prices);

    // Guarda cada corrección como precio vigente y conserva como sustituido el que había para la misma fecha y fuente, sin borrarlo
    void saveCorrections(List<MarketPrice> corrections);
}
