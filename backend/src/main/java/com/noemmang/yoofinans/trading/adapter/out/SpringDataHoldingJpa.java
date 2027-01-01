package com.noemmang.yoofinans.trading.adapter.out;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// Repositorio Spring Data de la tabla holdings; solo lo usa el adaptador de este paquete
interface SpringDataHoldingJpa extends JpaRepository<HoldingEntity, Long> {

    // Posición de una cartera en un instrumento
    Optional<HoldingEntity> findByPortfolioIdAndInstrumentId(Long portfolioId, Long instrumentId);

    // Posiciones de una cartera, ordenadas por instrumento
    List<HoldingEntity> findAllByPortfolioIdOrderByInstrumentIdAsc(Long portfolioId);

    // Dueños de las carteras que tienen el instrumento
    @Query(value = "select distinct p.user_id from holdings h join portfolios p on p.id = h.portfolio_id "
            + "where h.instrument_id = :instrumentId", nativeQuery = true)
    List<Long> findUserIdsByInstrumentId(@Param("instrumentId") Long instrumentId);
}
