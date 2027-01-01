package com.noemmang.yoofinans.notifications.application;

import com.noemmang.yoofinans.notifications.domain.Notification;

// Puerto para enviar también por correo un aviso, si su usuario lo quiere; un fallo de envío no se propaga
public interface NotificationMailer {

    void send(Notification notification);
}
