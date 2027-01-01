package com.noemmang.yoofinans.notifications.application;

import com.noemmang.yoofinans.notifications.domain.Notification;
import com.noemmang.yoofinans.notifications.domain.NotificationNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Casos de uso de las notificaciones; otros módulos publican aquí y la transacción es la de quien publica
@Service
@Transactional
public class NotificationService {

    public static final int PAGE_SIZE = 20;

    private final NotificationRepository notifications;

    private final NotificationMailer mailer;

    public NotificationService(NotificationRepository notifications, NotificationMailer mailer) {
        this.notifications = notifications;
        this.mailer = mailer;
    }

    // Guarda el aviso de la campana y lo manda por correo a quien lo tenga activado
    public void publish(Notification notification) {
        notifications.save(notification);
        mailer.send(notification);
    }

    // Página pedida del usuario; una negativa se trata como la primera
    @Transactional(readOnly = true)
    public NotificationPage list(Long userId, int page) {
        return notifications.findPage(userId, Math.max(page, 0), PAGE_SIZE);
    }

    @Transactional(readOnly = true)
    public int unreadCount(Long userId) {
        return notifications.countUnread(userId);
    }

    // Lanza NotificationNotFoundException si no es del usuario
    public void markRead(Long userId, Long notificationId) {
        if (!notifications.markRead(userId, notificationId)) {
            throw new NotificationNotFoundException();
        }
    }

    public void markAllRead(Long userId) {
        notifications.markAllRead(userId);
    }

    // Lanza NotificationNotFoundException si no es del usuario
    public void delete(Long userId, Long notificationId) {
        if (!notifications.delete(userId, notificationId)) {
            throw new NotificationNotFoundException();
        }
    }

    public void deleteAll(Long userId) {
        notifications.deleteAll(userId);
    }
}
