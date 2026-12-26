package com.noemmang.yoofinans.trading.adapter.in;

import com.noemmang.yoofinans.trading.application.FundOrderService;
import com.noemmang.yoofinans.trading.domain.FundOrder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

// Parte del Job: tras la ingestión ejecuta las órdenes de fondos que ya tengan valor liquidativo
@Component
@Profile("ingestion")
@Order(2)
class FundOrderJob implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(FundOrderJob.class);

    private final FundOrderService service;

    FundOrderJob(FundOrderService service) {
        this.service = service;
    }

    // El fallo de una orden no impide las demás, pero el Job termina con error
    @Override
    public void run(ApplicationArguments args) {
        int failures = 0;
        for (FundOrder order : service.findPending()) {
            try {
                service.execute(order.portfolioId(), order.id());
            } catch (RuntimeException e) {
                failures++;
                LOG.error("No se ha podido ejecutar la orden {}", order.id(), e);
            }
        }
        if (failures > 0) {
            throw new IllegalStateException("Han fallado " + failures + " orden(es)");
        }
    }
}
