package com.noemmang.yoofinans.trading.application;

import com.noemmang.yoofinans.trading.domain.FundOrder;
import java.util.List;
import java.util.Optional;

// Puerto de persistencia de órdenes de fondos
public interface FundOrderRepository {

    // Inserta la orden si no tiene id y la actualiza si lo tiene
    FundOrder save(FundOrder order);

    Optional<FundOrder> findById(Long id);

    // Órdenes pendientes o rechazadas de una cartera, de la más reciente a la más antigua
    List<FundOrder> findOpenByPortfolioId(Long portfolioId);

    // Todas las pendientes, en el orden en que se dieron
    List<FundOrder> findAllPending();

    // Ventas pendientes de un instrumento: sus participaciones están reservadas
    List<FundOrder> findPendingSells(Long portfolioId, Long instrumentId);

    void delete(Long id);
}
