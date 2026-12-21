package com.noemmang.yoofinans.marketdata.adapter.out;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// Repositorio Spring Data de la tabla market_prices; solo lo usa el adaptador de este paquete
interface SpringDataMarketPriceJpa extends JpaRepository<MarketPriceEntity, Long> {

    // Filas vigentes (no sustituidas) de un instrumento
    List<MarketPriceEntity> findByInstrumentIdAndSupersededAtIsNull(Long instrumentId);

    // Filas vigentes de un instrumento entre dos fechas (incluidas), ordenadas por fecha
    List<MarketPriceEntity> findByInstrumentIdAndPriceDateBetweenAndSupersededAtIsNullOrderByPriceDate(Long instrumentId,
                                                                                                       LocalDate from,
                                                                                                       LocalDate to);

    // Fila vigente de la sesión más reciente de un instrumento
    Optional<MarketPriceEntity> findFirstByInstrumentIdAndSupersededAtIsNullOrderByPriceDateDesc(Long instrumentId);

    // Fila vigente de un instrumento en una fecha exacta (si hubiera dos fuentes, la última guardada)
    Optional<MarketPriceEntity> findFirstByInstrumentIdAndPriceDateAndSupersededAtIsNullOrderByIdDesc(Long instrumentId,
                                                                                                       LocalDate priceDate);

    // Marca como sustituido el precio vigente de esa fecha y fuente; se ejecuta al momento, antes de insertar el corregido
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update MarketPriceEntity p set p.supersededAt = :at "
            + "where p.instrumentId = :instrumentId and p.priceDate = :priceDate and p.source = :source and p.supersededAt is null")
    int supersedeCurrent(@Param("instrumentId") Long instrumentId, @Param("priceDate") LocalDate priceDate,
                         @Param("source") String source, @Param("at") Instant at);
}
