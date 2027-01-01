package com.noemmang.yoofinans.identity.adapter.in;

import com.noemmang.yoofinans.identity.application.ExpiredTokenCleanupService;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

// Limpieza al final del Job: borra los refresh tokens caducados
@Component
@Profile("ingestion")
@Order(4)
class TokenCleanupJob implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(TokenCleanupJob.class);

    private final ExpiredTokenCleanupService cleanupService;

    TokenCleanupJob(ExpiredTokenCleanupService cleanupService) {
        this.cleanupService = cleanupService;
    }

    @Override
    public void run(ApplicationArguments args) {
        LOG.info("Refresh tokens caducados borrados: {}", cleanupService.deleteExpired(Instant.now()));
    }
}
