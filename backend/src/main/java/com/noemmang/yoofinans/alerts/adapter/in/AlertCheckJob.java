package com.noemmang.yoofinans.alerts.adapter.in;

import com.noemmang.yoofinans.alerts.application.AlertService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

// Última parte del Job: revisa las alertas con los precios recién guardados
// Si la ingestión o un plan fallan no llega aquí; la siguiente ejecución revisa desde la creación de cada alerta
@Component
@Profile("ingestion")
@Order(3)
class AlertCheckJob implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(AlertCheckJob.class);

    private final AlertService alertService;

    AlertCheckJob(AlertService alertService) {
        this.alertService = alertService;
    }

    @Override
    public void run(ApplicationArguments args) {
        LOG.info("Alertas de precio que han saltado: {}", alertService.checkPending());
    }
}
