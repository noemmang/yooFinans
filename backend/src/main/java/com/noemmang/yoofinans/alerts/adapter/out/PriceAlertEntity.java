package com.noemmang.yoofinans.alerts.adapter.out;

import com.noemmang.yoofinans.alerts.domain.AlertDirection;
import com.noemmang.yoofinans.alerts.domain.PriceAlert;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;

// Fila de la tabla price_alerts; created_at lo pone la base de datos
@Entity
@Table(name = "price_alerts")
public class PriceAlertEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "instrument_id", nullable = false)
    private Long instrumentId;

    @Enumerated(EnumType.STRING)
    @Column(name = "direction", nullable = false, length = 10)
    private AlertDirection direction;

    @Column(name = "target_price", nullable = false, precision = 19, scale = 6)
    private BigDecimal targetPrice;

    @Column(name = "watch_from", nullable = false)
    private LocalDate watchFrom;

    @Column(name = "triggered_date")
    private LocalDate triggeredDate;

    @Column(name = "triggered_price", precision = 19, scale = 6)
    private BigDecimal triggeredPrice;

    @Column(name = "seen", nullable = false)
    private boolean seen;

    protected PriceAlertEntity() {
    }

    PriceAlertEntity(PriceAlert alert) {
        this.id = alert.id();
        this.userId = alert.userId();
        this.instrumentId = alert.instrumentId();
        this.direction = alert.direction();
        this.targetPrice = alert.targetPrice();
        this.watchFrom = alert.watchFrom();
        this.triggeredDate = alert.triggeredDate();
        this.triggeredPrice = alert.triggeredPrice();
        this.seen = alert.seen();
    }

    PriceAlert toDomain() {
        return new PriceAlert(id, userId, instrumentId, direction, targetPrice, watchFrom, triggeredDate,
                triggeredPrice, seen);
    }
}
