package com.noemmang.yoofinans.marketdata.adapter.out;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

// Repositorio Spring Data de la tabla market_prices; solo lo usa el adaptador de este paquete
interface SpringDataMarketPriceJpa extends JpaRepository<MarketPriceEntity, Long> {

    // Todas las filas de un instrumento
    List<MarketPriceEntity> findByInstrumentId(Long instrumentId);

    // Filas de un instrumento entre dos fechas (incluidas), ordenadas por fecha
    List<MarketPriceEntity> findByInstrumentIdAndPriceDateBetweenOrderByPriceDate(Long instrumentId, LocalDate from,
                                                                                 LocalDate to);
}
