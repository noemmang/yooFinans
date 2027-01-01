package com.noemmang.yoofinans.notifications.adapter.out;

import com.noemmang.yoofinans.notifications.domain.Notification;
import com.noemmang.yoofinans.notifications.domain.NotificationType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import org.hibernate.annotations.CreationTimestamp;

// Fila de la tabla notifications
@Entity
@Table(name = "notifications")
public class NotificationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "notification_type", nullable = false, length = 20)
    private NotificationType type;

    @Column(name = "ticker", length = 20)
    private String ticker;

    @Column(name = "portfolio_id")
    private Long portfolioId;

    @Column(name = "event_date")
    private LocalDate eventDate;

    @Column(name = "price", precision = 19, scale = 6)
    private BigDecimal price;

    @Column(name = "target_price", precision = 19, scale = 6)
    private BigDecimal targetPrice;

    @Column(name = "previous_price", precision = 19, scale = 6)
    private BigDecimal previousPrice;

    @Column(name = "amount", precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "purchases")
    private Integer purchases;

    @Column(name = "is_read", nullable = false)
    private boolean read;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected NotificationEntity() {
    }

    NotificationEntity(Notification notification) {
        this.id = notification.id();
        this.userId = notification.userId();
        this.type = notification.type();
        this.ticker = notification.ticker();
        this.portfolioId = notification.portfolioId();
        this.eventDate = notification.eventDate();
        this.price = notification.price();
        this.targetPrice = notification.targetPrice();
        this.amount = notification.amount();
        this.purchases = notification.purchases();
        this.read = notification.read();
        this.previousPrice = notification.previousPrice();
    }

    Notification toDomain() {
        return new Notification(id, userId, type, ticker, portfolioId, eventDate, price, targetPrice, amount,
                purchases, read, createdAt, previousPrice);
    }
}
