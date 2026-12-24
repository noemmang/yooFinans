package com.noemmang.yoofinans.marketdata.adapter.in;

import com.noemmang.yoofinans.marketdata.application.PriceIngestionService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

// Punto de entrada del Job: con el perfil ingestion ejecuta la ingestión y termina; si algo falla, sale con error
@Component
@Profile("ingestion")
@Order(1)
class PriceIngestionJob implements ApplicationRunner {

    private final PriceIngestionService ingestionService;

    PriceIngestionJob(PriceIngestionService ingestionService) {
        this.ingestionService = ingestionService;
    }

    @Override
    public void run(ApplicationArguments args) {
        int failures = ingestionService.ingestAll();
        if (failures > 0) {
            throw new IllegalStateException("La ingestión ha fallado en " + failures + " instrumento(s)");
        }
    }
}
