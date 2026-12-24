package com.noemmang.yoofinans.alerts.adapter.out;

import com.noemmang.yoofinans.alerts.application.AlertRepository;
import com.noemmang.yoofinans.alerts.domain.PriceAlert;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Repository;

// Implementa el puerto de alertas con JPA
@Repository
class JpaAlertRepository implements AlertRepository {

    private final SpringDataAlertJpa jpa;

    JpaAlertRepository(SpringDataAlertJpa jpa) {
        this.jpa = jpa;
    }

    @Override
    public PriceAlert save(PriceAlert alert) {
        return jpa.saveAndFlush(new PriceAlertEntity(alert)).toDomain();
    }

    @Override
    public List<PriceAlert> findAllByUserId(Long userId) {
        return jpa.findAllByUserIdOrderByIdDesc(userId).stream().map(PriceAlertEntity::toDomain).toList();
    }

    @Override
    public List<PriceAlert> findPending() {
        return jpa.findAllByTriggeredDateIsNullOrderByIdAsc().stream().map(PriceAlertEntity::toDomain).toList();
    }

    @Override
    public int countByUserId(Long userId) {
        return jpa.countByUserId(userId);
    }

    @Override
    public int countUnseen(Long userId) {
        return jpa.countByUserIdAndSeenFalseAndTriggeredDateIsNotNull(userId);
    }

    @Override
    public boolean trigger(Long id, LocalDate date, BigDecimal price) {
        return jpa.trigger(id, date, price) == 1;
    }

    @Override
    public void markSeen(Long userId) {
        jpa.markSeen(userId);
    }

    @Override
    public boolean delete(Long userId, Long id) {
        return jpa.deleteOwned(userId, id) == 1;
    }
}
