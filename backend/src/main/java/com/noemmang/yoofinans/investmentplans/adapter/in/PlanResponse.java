package com.noemmang.yoofinans.investmentplans.adapter.in;

import com.noemmang.yoofinans.investmentplans.domain.Frequency;
import com.noemmang.yoofinans.investmentplans.domain.InvestmentPlan;
import java.math.BigDecimal;
import java.time.LocalDate;

// Plan periódico para la API; nextDate es la fecha prevista de la siguiente compra
public record PlanResponse(Long id, Long instrumentId, BigDecimal amount, Frequency frequency, int every,
                           LocalDate startDate, LocalDate nextDate) {

    static PlanResponse from(InvestmentPlan plan) {
        return new PlanResponse(plan.id(), plan.instrumentId(), plan.amount(), plan.frequency(), plan.every(),
                plan.startDate(), plan.nextDate());
    }
}
