package com.noemmang.yoofinans.investmentplans.domain;

import com.noemmang.yoofinans.marketdata.domain.MarketPrice;
import com.noemmang.yoofinans.marketdata.domain.ValidationStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

// Plan periódico de compra; executions son los periodos ya resueltos e id es null hasta que se guarda
public record InvestmentPlan(Long id, Long portfolioId, Long instrumentId, BigDecimal amount, Frequency frequency,
                             LocalDate startDate, int executions) {

    // Días de espera a partir de los cuales un periodo se omite por falta de precios
    private static final long MAX_WAIT_DAYS = 7;

    // Sesiones en las que hay que comprar, el plan ya avanzado y las fechas de los periodos omitidos
    public record Due(List<MarketPrice> sessions, InvestmentPlan plan, List<LocalDate> skipped) {
    }

    // Fecha prevista del siguiente periodo; se calcula desde el inicio para no desplazar el día del mes (31 de enero, 28 de febrero, 31 de marzo)
    public LocalDate nextDate() {
        return switch (frequency) {
            case DAILY -> startDate.plusDays(executions);
            case WEEKLY -> startDate.plusWeeks(executions);
            case MONTHLY -> startDate.plusMonths(executions);
            case QUARTERLY -> startDate.plusMonths(executions * 3L);
            case ANNUAL -> startDate.plusYears(executions);
        };
    }

    // Recibe los precios ordenados por fecha y resuelve todos los periodos que ya tienen sesión
    // Cada periodo compra en la primera sesión no sospechosa desde su fecha; si tarda 7 días o más, se omite
    // El plan diario compra una vez en cada sesión: los días sin mercado no acumulan compras
    public Due due(List<MarketPrice> prices) {
        List<MarketPrice> reliable = prices.stream()
                .filter(price -> price.validationStatus() != ValidationStatus.SUSPECT)
                .toList();
        List<MarketPrice> sessions = new ArrayList<>();
        List<LocalDate> skipped = new ArrayList<>();
        InvestmentPlan plan = this;
        int index = 0;
        while (true) {
            LocalDate date = plan.nextDate();
            while (index < reliable.size() && reliable.get(index).priceDate().isBefore(date)) {
                index++;
            }
            if (index == reliable.size()) {
                return new Due(sessions, plan, skipped);
            }
            MarketPrice price = reliable.get(index);
            boolean daily = frequency == Frequency.DAILY;
            if (daily || ChronoUnit.DAYS.between(date, price.priceDate()) < MAX_WAIT_DAYS) {
                sessions.add(price);
            } else {
                skipped.add(date);
            }
            // En el diario se dan por resueltos todos los días hasta la sesión comprada
            int next = daily ? (int) ChronoUnit.DAYS.between(startDate, price.priceDate()) + 1 : plan.executions + 1;
            plan = new InvestmentPlan(id, portfolioId, instrumentId, amount, frequency, startDate, next);
        }
    }
}
