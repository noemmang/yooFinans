package com.noemmang.yoofinans.alerts.adapter.out;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// Repositorio Spring Data de la tabla price_alerts
interface SpringDataAlertJpa extends JpaRepository<PriceAlertEntity, Long> {

    List<PriceAlertEntity> findAllByUserIdOrderByIdDesc(Long userId);

    List<PriceAlertEntity> findAllByTriggeredDateIsNullOrderByIdAsc();

    int countByUserId(Long userId);

    int countByUserIdAndSeenFalseAndTriggeredDateIsNotNull(Long userId);

    // Actualiza solo una fila existente y pendiente: si el usuario la borró mientras el Job corría, no reaparece
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update PriceAlertEntity a set a.triggeredDate = :date, a.triggeredPrice = :price "
            + "where a.id = :id and a.triggeredDate is null")
    int trigger(@Param("id") Long id, @Param("date") LocalDate date, @Param("price") BigDecimal price);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update PriceAlertEntity a set a.seen = true where a.userId = :userId and a.triggeredDate is not null")
    int markSeen(@Param("userId") Long userId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from PriceAlertEntity a where a.id = :id and a.userId = :userId")
    int deleteOwned(@Param("userId") Long userId, @Param("id") Long id);
}
