package com.noemmang.yoofinans.notifications.adapter.in;

import com.noemmang.yoofinans.notifications.application.NotificationPage;
import java.util.List;

// Página de notificaciones para la API
public record NotificationPageResponse(List<NotificationResponse> items, int page, int totalPages) {

    static NotificationPageResponse from(NotificationPage page) {
        return new NotificationPageResponse(page.items().stream().map(NotificationResponse::from).toList(),
                page.page(), page.totalPages());
    }
}
