package com.noemmang.yoofinans.notifications.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

// Aviso de un usuario; los datos que no apliquen al tipo van a null, e id y createdAt hasta que se guarda
public record Notification(Long id, Long userId, NotificationType type, String ticker, Long portfolioId,
                           LocalDate eventDate, BigDecimal price, BigDecimal targetPrice, BigDecimal amount,
                           Integer purchases, boolean read, Instant createdAt) {

    // Aviso de cuenta recién creada
    public static Notification welcome(Long userId) {
        return new Notification(null, userId, NotificationType.WELCOME, null, null, null, null, null, null, null,
                false, null);
    }

    // Aviso de alerta cumplida; type es PRICE_ABOVE o PRICE_BELOW y price el cierre de la sesión que la cumplió
    public static Notification priceReached(Long userId, NotificationType type, String ticker, BigDecimal targetPrice,
                                            LocalDate date, BigDecimal price) {
        return new Notification(null, userId, type, ticker, null, date, price, targetPrice, null, null, false, null);
    }

    // Aviso de las compras que un plan ha hecho de una vez; amount es la suma invertida sin comisiones
    public static Notification planExecuted(Long userId, Long portfolioId, String ticker, int purchases,
                                            BigDecimal amount, LocalDate lastDate) {
        return new Notification(null, userId, NotificationType.PLAN_EXECUTED, ticker, portfolioId, lastDate, null,
                null, amount, purchases, false, null);
    }

    // Aviso de una orden de fondo ejecutada; amount es el importe sin comisión
    public static Notification orderExecuted(Long userId, Long portfolioId, boolean buy, String ticker,
                                             LocalDate date, BigDecimal price, BigDecimal amount) {
        return new Notification(null, userId, buy ? NotificationType.ORDER_BOUGHT : NotificationType.ORDER_SOLD,
                ticker, portfolioId, date, price, null, amount, null, false, null);
    }

    // Aviso de un traspaso ejecutado; ticker es el del fondo de destino
    public static Notification orderTransferred(Long userId, Long portfolioId, String ticker, LocalDate date,
                                                BigDecimal amount) {
        return new Notification(null, userId, NotificationType.ORDER_TRANSFERRED, ticker, portfolioId, date, null,
                null, amount, null, false, null);
    }

    // Aviso de una orden rechazada; date es su fecha de valoración
    public static Notification orderRejected(Long userId, Long portfolioId, String ticker, LocalDate date) {
        return new Notification(null, userId, NotificationType.ORDER_REJECTED, ticker, portfolioId, date, null, null,
                null, null, false, null);
    }
}
