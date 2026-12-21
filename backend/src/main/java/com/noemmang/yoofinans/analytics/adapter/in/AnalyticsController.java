package com.noemmang.yoofinans.analytics.adapter.in;

import com.noemmang.yoofinans.analytics.application.AnalyticsService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// API REST del resumen de una cartera; el usuario sale siempre del token
@RestController
@RequestMapping("/api/portfolios/{portfolioId}/summary")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    // GET: patrimonio, rentabilidad, ganancias, comisiones y distribución; 404 si la cartera no es del usuario
    @GetMapping
    public PortfolioSummaryResponse summary(@AuthenticationPrincipal Jwt jwt, @PathVariable Long portfolioId) {
        return PortfolioSummaryResponse.from(analyticsService.summary(Long.valueOf(jwt.getSubject()), portfolioId));
    }
}
