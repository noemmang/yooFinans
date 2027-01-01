package com.noemmang.yoofinans.trading.application;

import com.noemmang.yoofinans.trading.domain.Holding;
import java.util.List;
import java.util.Optional;

// Puerto de persistencia de posiciones
public interface HoldingRepository {

    // Posición de una cartera en un instrumento, o vacío si no tiene participaciones
    Optional<Holding> findByPortfolioIdAndInstrumentId(Long portfolioId, Long instrumentId);

    // Posiciones de una cartera, ordenadas por instrumento
    List<Holding> findAllByPortfolioId(Long portfolioId);

    // Inserta la posición si no tiene id y la actualiza si lo tiene; devuelve la guardada
    Holding save(Holding holding);

    // Borra una posición por su id
    void delete(Long id);

    // Usuarios con participaciones del instrumento en alguna cartera, sin repetir
    List<Long> findUserIdsByInstrumentId(Long instrumentId);
}
