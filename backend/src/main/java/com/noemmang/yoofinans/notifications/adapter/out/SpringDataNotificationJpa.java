package com.noemmang.yoofinans.notifications.adapter.out;

import com.noemmang.yoofinans.notifications.domain.NotificationType;
import java.time.Instant;
import java.time.LocalDate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// Repositorio Spring Data de la tabla notifications
interface SpringDataNotificationJpa extends JpaRepository<NotificationEntity, Long> {

    Page<NotificationEntity> findAllByUserIdOrderByIdDesc(Long userId, Pageable pageable);

    int countByUserIdAndReadFalse(Long userId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update NotificationEntity n set n.read = true where n.id = :id and n.userId = :userId")
    int markRead(@Param("userId") Long userId, @Param("id") Long id);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update NotificationEntity n set n.read = true where n.userId = :userId and n.read = false")
    int markAllRead(@Param("userId") Long userId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from NotificationEntity n where n.id = :id and n.userId = :userId")
    int deleteOwned(@Param("userId") Long userId, @Param("id") Long id);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from NotificationEntity n where n.userId = :userId")
    int deleteAllOwned(@Param("userId") Long userId);

    boolean existsByUserIdAndTypeAndPortfolioIdAndTickerAndEventDate(Long userId, NotificationType type,
                                                                     Long portfolioId, String ticker,
                                                                     LocalDate eventDate);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from NotificationEntity n where n.createdAt < :limit")
    int deleteCreatedBefore(@Param("limit") Instant limit);
}
