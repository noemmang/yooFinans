package com.noemmang.yoofinans.trading.adapter.out;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// Repositorio Spring Data de la tabla transactions; solo lo usa el adaptador de este paquete
interface SpringDataTransactionJpa extends JpaRepository<TransactionEntity, Long> {

    // Operaciones de una cartera, de la más reciente a la más antigua
    List<TransactionEntity> findAllByPortfolioIdOrderByExecutionDateDescIdDesc(Long portfolioId);

    // Fecha de ejecución más reciente de una cartera; null si no tiene operaciones
    @Query("select max(t.executionDate) from TransactionEntity t where t.portfolioId = :portfolioId")
    LocalDate findLastExecutionDate(@Param("portfolioId") Long portfolioId);
}
