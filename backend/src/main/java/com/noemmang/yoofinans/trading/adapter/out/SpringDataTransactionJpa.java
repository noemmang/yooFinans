package com.noemmang.yoofinans.trading.adapter.out;

import com.noemmang.yoofinans.trading.domain.TransactionType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// Repositorio Spring Data de la tabla transactions; solo lo usa el adaptador de este paquete
interface SpringDataTransactionJpa extends JpaRepository<TransactionEntity, Long> {

    // Operaciones de una cartera, de la más reciente a la más antigua
    List<TransactionEntity> findAllByPortfolioIdOrderByExecutionDateDescIdDesc(Long portfolioId);

    // Página filtrada: types trae los tipos admitidos e instrumentId = 0 significa todos (los ids empiezan en 1)
    @Query("select t from TransactionEntity t where t.portfolioId = :portfolioId and t.type in :types "
            + "and (:instrumentId = 0 or t.instrumentId = :instrumentId) order by t.executionDate desc, t.id desc")
    Page<TransactionEntity> findPage(@Param("portfolioId") Long portfolioId, @Param("types") Collection<TransactionType> types,
                                     @Param("instrumentId") long instrumentId, Pageable pageable);

    // Fecha de ejecución más reciente de un instrumento en la cartera; null si no tiene operaciones
    @Query("select max(t.executionDate) from TransactionEntity t where t.portfolioId = :portfolioId and t.instrumentId = :instrumentId")
    LocalDate findLastExecutionDate(@Param("portfolioId") Long portfolioId,
                                    @Param("instrumentId") Long instrumentId);

    // Cambia solo la comisión; vacía la caché de JPA para que las lecturas siguientes vean el valor nuevo
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update TransactionEntity t set t.fee = :fee where t.id = :id")
    void updateFee(@Param("id") Long id, @Param("fee") BigDecimal fee);
}
