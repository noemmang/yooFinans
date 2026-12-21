package com.noemmang.yoofinans.trading.adapter.out;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

// Repositorio Spring Data de la tabla holdings; solo lo usa el adaptador de este paquete
interface SpringDataHoldingJpa extends JpaRepository<HoldingEntity, Long> {

    // Posición de una cartera en un instrumento
    Optional<HoldingEntity> findByPortfolioIdAndInstrumentId(Long portfolioId, Long instrumentId);

    // Posiciones de una cartera, ordenadas por instrumento
    List<HoldingEntity> findAllByPortfolioIdOrderByInstrumentIdAsc(Long portfolioId);
}
