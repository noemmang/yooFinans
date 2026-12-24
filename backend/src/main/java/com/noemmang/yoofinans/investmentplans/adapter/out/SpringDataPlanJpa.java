package com.noemmang.yoofinans.investmentplans.adapter.out;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

// Repositorio Spring Data de la tabla investment_plans
interface SpringDataPlanJpa extends JpaRepository<InvestmentPlanEntity, Long> {

    List<InvestmentPlanEntity> findAllByPortfolioIdOrderByIdAsc(Long portfolioId);
}
