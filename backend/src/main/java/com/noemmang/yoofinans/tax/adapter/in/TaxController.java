package com.noemmang.yoofinans.tax.adapter.in;

import com.noemmang.yoofinans.tax.application.TaxService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// API REST de la estimación fiscal; el usuario sale siempre del token
@RestController
@RequestMapping("/api/portfolios/{portfolioId}")
public class TaxController {

    private final TaxService taxService;

    public TaxController(TaxService taxService) {
        this.taxService = taxService;
    }

    // GET: ganancias realizadas e impuesto estimado por ejercicio; 404 si la cartera no es del usuario
    @GetMapping("/tax")
    public TaxReportResponse tax(@AuthenticationPrincipal Jwt jwt, @PathVariable Long portfolioId) {
        return TaxReportResponse.from(taxService.report(Long.valueOf(jwt.getSubject()), portfolioId));
    }
}
