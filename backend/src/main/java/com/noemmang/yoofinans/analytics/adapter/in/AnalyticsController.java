package com.noemmang.yoofinans.analytics.adapter.in;

import com.noemmang.yoofinans.analytics.application.AnalyticsService;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// API REST del análisis de una cartera; el usuario sale siempre del token
@RestController
@RequestMapping("/api/portfolios/{portfolioId}")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    // GET: patrimonio, rentabilidad, ganancias, comisiones y distribución; 404 si la cartera no es del usuario
    @GetMapping("/summary")
    public PortfolioSummaryResponse summary(@AuthenticationPrincipal Jwt jwt, @PathVariable Long portfolioId) {
        return PortfolioSummaryResponse.from(analyticsService.summary(Long.valueOf(jwt.getSubject()), portfolioId));
    }

    // GET .../evolution/instruments: ganancia y rentabilidad de cada instrumento sesión a sesión
    @GetMapping("/evolution/instruments")
    public List<InstrumentEvolutionResponse> instrumentEvolution(@AuthenticationPrincipal Jwt jwt,
                                                                 @PathVariable Long portfolioId) {
        return analyticsService.instrumentEvolution(Long.valueOf(jwt.getSubject()), portfolioId).stream()
                .map(InstrumentEvolutionResponse::from)
                .toList();
    }

    // GET .../evolution: patrimonio sesión a sesión; 404 si la cartera no es del usuario
    @GetMapping("/evolution")
    public PortfolioEvolutionResponse evolution(@AuthenticationPrincipal Jwt jwt, @PathVariable Long portfolioId) {
        return PortfolioEvolutionResponse.from(analyticsService.evolution(Long.valueOf(jwt.getSubject()), portfolioId));
    }
}
