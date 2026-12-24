package com.noemmang.yoofinans.investmentplans.adapter.in;

import com.noemmang.yoofinans.investmentplans.application.PlanService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// API de planes periódicos; el usuario sale siempre del token
@RestController
@RequestMapping("/api/portfolios/{portfolioId}/plans")
public class PlanController {

    private final PlanService planService;

    public PlanController(PlanService planService) {
        this.planService = planService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PlanResponse create(@AuthenticationPrincipal Jwt jwt, @PathVariable Long portfolioId,
                               @Valid @RequestBody CreatePlanRequest request) {
        return PlanResponse.from(planService.create(userId(jwt), portfolioId, request.instrumentId(), request.amount(),
                request.frequency(), request.every(), request.startDate()));
    }

    @GetMapping
    public List<PlanResponse> list(@AuthenticationPrincipal Jwt jwt, @PathVariable Long portfolioId) {
        return planService.list(userId(jwt), portfolioId).stream().map(PlanResponse::from).toList();
    }

    @DeleteMapping("/{planId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long portfolioId, @PathVariable Long planId) {
        planService.delete(userId(jwt), portfolioId, planId);
    }

    private static Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
