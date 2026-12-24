package com.noemmang.yoofinans.investmentplans.adapter.out;

import com.noemmang.yoofinans.investmentplans.application.PlanRepository;
import com.noemmang.yoofinans.investmentplans.domain.InvestmentPlan;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

// Implementa el puerto de planes con JPA
@Repository
class JpaPlanRepository implements PlanRepository {

    private final SpringDataPlanJpa jpa;

    JpaPlanRepository(SpringDataPlanJpa jpa) {
        this.jpa = jpa;
    }

    @Override
    public InvestmentPlan save(InvestmentPlan plan) {
        return jpa.save(new InvestmentPlanEntity(plan)).toDomain();
    }

    @Override
    public Optional<InvestmentPlan> findById(Long id) {
        return jpa.findById(id).map(InvestmentPlanEntity::toDomain);
    }

    @Override
    public List<InvestmentPlan> findAllByPortfolioId(Long portfolioId) {
        return jpa.findAllByPortfolioIdOrderByIdAsc(portfolioId).stream().map(InvestmentPlanEntity::toDomain).toList();
    }

    @Override
    public List<InvestmentPlan> findAll() {
        return jpa.findAll().stream().map(InvestmentPlanEntity::toDomain).toList();
    }

    @Override
    public void delete(Long id) {
        jpa.deleteById(id);
    }
}
