package com.noemmang.yoofinans.investmentplans.adapter.in;

import com.noemmang.yoofinans.investmentplans.application.PlanService;
import com.noemmang.yoofinans.investmentplans.domain.InvestmentPlan;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

// Segunda parte del Job: tras la ingestión ejecuta los planes; si la ingestión falla no llega aquí y se recupera en la siguiente
@Component
@Profile("ingestion")
@Order(2)
class InvestmentPlanJob implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(InvestmentPlanJob.class);

    private final PlanService planService;

    InvestmentPlanJob(PlanService planService) {
        this.planService = planService;
    }

    // El fallo de un plan no impide los demás, pero el Job termina con error
    @Override
    public void run(ApplicationArguments args) {
        int failures = 0;
        for (InvestmentPlan plan : planService.findAll()) {
            try {
                planService.run(plan.portfolioId(), plan.id());
            } catch (RuntimeException e) {
                failures++;
                LOG.error("No se ha podido ejecutar el plan {}", plan.id(), e);
                notifyFailure(plan);
            }
        }
        if (failures > 0) {
            throw new IllegalStateException("Han fallado " + failures + " plan(es)");
        }
    }

    // Si tampoco se puede avisar, queda en el log y se sigue con el resto
    private void notifyFailure(InvestmentPlan plan) {
        try {
            planService.notifyFailure(plan.portfolioId(), plan.id());
        } catch (RuntimeException e) {
            LOG.error("No se ha podido avisar del fallo del plan {}", plan.id(), e);
        }
    }
}
