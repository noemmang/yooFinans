package com.noemmang.yoofinans.notifications.adapter.out;

import com.noemmang.yoofinans.notifications.application.NotificationPage;
import com.noemmang.yoofinans.notifications.application.NotificationRepository;
import com.noemmang.yoofinans.notifications.domain.Notification;
import com.noemmang.yoofinans.notifications.domain.NotificationType;
import java.time.Instant;
import java.time.LocalDate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// Implementa el puerto de notificaciones con JPA
@Repository
class JpaNotificationRepository implements NotificationRepository {

    private final SpringDataNotificationJpa jpa;

    JpaNotificationRepository(SpringDataNotificationJpa jpa) {
        this.jpa = jpa;
    }

    @Override
    public Notification save(Notification notification) {
        return jpa.saveAndFlush(new NotificationEntity(notification)).toDomain();
    }

    @Override
    public NotificationPage findPage(Long userId, int page, int size) {
        Page<NotificationEntity> result = jpa.findAllByUserIdOrderByIdDesc(userId, PageRequest.of(page, size));
        return new NotificationPage(result.getContent().stream().map(NotificationEntity::toDomain).toList(), page,
                result.getTotalPages());
    }

    @Override
    public int countUnread(Long userId) {
        return jpa.countByUserIdAndReadFalse(userId);
    }

    @Override
    public boolean markRead(Long userId, Long id) {
        return jpa.markRead(userId, id) == 1;
    }

    @Override
    public void markAllRead(Long userId) {
        jpa.markAllRead(userId);
    }

    @Override
    public boolean delete(Long userId, Long id) {
        return jpa.deleteOwned(userId, id) == 1;
    }

    @Override
    public void deleteAll(Long userId) {
        jpa.deleteAllOwned(userId);
    }

    @Override
    public boolean exists(Long userId, NotificationType type, Long portfolioId, String ticker, LocalDate eventDate) {
        return jpa.existsByUserIdAndTypeAndPortfolioIdAndTickerAndEventDate(userId, type, portfolioId, ticker,
                eventDate);
    }

    @Override
    @Transactional
    public int deleteCreatedBefore(Instant limit) {
        return jpa.deleteCreatedBefore(limit);
    }
}
