package com.noemmang.yoofinans.notifications.adapter.in;

import com.noemmang.yoofinans.notifications.application.NotificationService;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

// Limpieza al final del Job: borra las notificaciones antiguas
@Component
@Profile("ingestion")
@Order(4)
class NotificationCleanupJob implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(NotificationCleanupJob.class);

    private final NotificationService notificationService;

    NotificationCleanupJob(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Override
    public void run(ApplicationArguments args) {
        LOG.info("Notificaciones antiguas borradas: {}", notificationService.deleteExpired(Instant.now()));
    }
}
