package com.noemmang.yoofinans.investmentplans.application;

import com.noemmang.yoofinans.investmentplans.domain.InvestmentPlan;
import java.util.List;
import java.util.Optional;

// Puerto de persistencia de planes periódicos
public interface PlanRepository {

    // Guarda un plan nuevo o actualiza uno existente y lo devuelve con su id
    InvestmentPlan save(InvestmentPlan plan);

    Optional<InvestmentPlan> findById(Long id);

    // Planes de una cartera, del más antiguo al más reciente
    List<InvestmentPlan> findAllByPortfolioId(Long portfolioId);

    List<InvestmentPlan> findAll();

    void delete(Long id);
}
