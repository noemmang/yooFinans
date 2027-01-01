package com.noemmang.yoofinans.notifications.application;

import com.noemmang.yoofinans.notifications.domain.Notification;
import com.noemmang.yoofinans.notifications.domain.NotificationType;
import java.time.Instant;
import java.time.LocalDate;

// Puerto de persistencia de las notificaciones; toda consulta va limitada al usuario
public interface NotificationRepository {

    // Guarda una notificación nueva y la devuelve con su id y fecha
    Notification save(Notification notification);

    // Una página del usuario, de la más reciente a la más antigua
    NotificationPage findPage(Long userId, int page, int size);

    int countUnread(Long userId);

    // Marca como leída solo si es del usuario; devuelve si la encontró
    boolean markRead(Long userId, Long id);

    void markAllRead(Long userId);

    // Borra solo si es del usuario; devuelve si borró algo
    boolean delete(Long userId, Long id);

    void deleteAll(Long userId);

    // Indica si el usuario ya tiene ese mismo aviso
    boolean exists(Long userId, NotificationType type, Long portfolioId, String ticker, LocalDate eventDate);

    // Borra los avisos de cualquier usuario creados antes de ese instante; devuelve cuántos
    int deleteCreatedBefore(Instant limit);
}
