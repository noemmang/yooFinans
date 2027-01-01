package com.noemmang.yoofinans.notifications.adapter.in;

import com.noemmang.yoofinans.notifications.domain.Notification;
import com.noemmang.yoofinans.notifications.domain.NotificationType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

// Notificación para la API; los datos que no apliquen al tipo van a null
public record NotificationResponse(Long id, NotificationType type, String ticker, Long portfolioId,
                                   LocalDate eventDate, BigDecimal price, BigDecimal targetPrice, BigDecimal amount,
                                   Integer purchases, boolean read, Instant createdAt,
                                   BigDecimal previousPrice) {

    static NotificationResponse from(Notification n) {
        return new NotificationResponse(n.id(), n.type(), n.ticker(), n.portfolioId(), n.eventDate(), n.price(),
                n.targetPrice(), n.amount(), n.purchases(), n.read(), n.createdAt(), n.previousPrice());
    }
}
