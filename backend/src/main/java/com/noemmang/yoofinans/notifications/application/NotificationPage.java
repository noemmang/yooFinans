package com.noemmang.yoofinans.notifications.application;

import com.noemmang.yoofinans.notifications.domain.Notification;
import java.util.List;

// Página de notificaciones: elementos, número de página (desde 0) y total de páginas
public record NotificationPage(List<Notification> items, int page, int totalPages) {
}
