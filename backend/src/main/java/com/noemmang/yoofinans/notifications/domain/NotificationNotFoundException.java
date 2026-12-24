package com.noemmang.yoofinans.notifications.domain;

// La notificación no existe o es de otro usuario
public class NotificationNotFoundException extends RuntimeException {

    public NotificationNotFoundException() {
        super("Notification not found");
    }
}
