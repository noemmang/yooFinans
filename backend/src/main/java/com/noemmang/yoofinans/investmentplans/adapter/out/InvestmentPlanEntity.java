package com.noemmang.yoofinans.investmentplans.adapter.out;

import com.noemmang.yoofinans.investmentplans.domain.Frequency;
import com.noemmang.yoofinans.investmentplans.domain.InvestmentPlan;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;

// Fila de la tabla investment_plans
@Entity
@Table(name = "investment_plans")
public class InvestmentPlanEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "portfolio_id", nullable = false)
    private Long portfolioId;

    @Column(name = "instrument_id", nullable = false)
    private Long instrumentId;

    @Column(name = "amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "frequency", nullable = false, length = 10)
    private Frequency frequency;

    @Column(name = "every_count", nullable = false)
    private int every;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "executions", nullable = false)
    private int executions;

    protected InvestmentPlanEntity() {
    }

    InvestmentPlanEntity(InvestmentPlan plan) {
        this.id = plan.id();
        this.portfolioId = plan.portfolioId();
        this.instrumentId = plan.instrumentId();
        this.amount = plan.amount();
        this.frequency = plan.frequency();
        this.every = plan.every();
        this.startDate = plan.startDate();
        this.executions = plan.executions();
    }

    InvestmentPlan toDomain() {
        return new InvestmentPlan(id, portfolioId, instrumentId, amount, frequency, every, startDate, executions);
    }
}
