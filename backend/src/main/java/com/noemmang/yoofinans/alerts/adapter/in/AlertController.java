package com.noemmang.yoofinans.alerts.adapter.in;

import com.noemmang.yoofinans.alerts.application.AlertService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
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

// API de alertas de precio (exige token); cada usuario solo ve las suyas
@RestController
@RequestMapping("/api/alerts")
public class AlertController {

    private final AlertService alertService;

    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AlertResponse create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateAlertRequest request) {
        return AlertResponse.from(alertService.create(userId(jwt), request.instrumentId(), request.direction(),
                request.targetPrice()));
    }

    @GetMapping
    public List<AlertResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return alertService.list(userId(jwt)).stream().map(AlertResponse::from).toList();
    }

    // Número de avisos sin ver, para la insignia de la pestaña
    @GetMapping("/unseen-count")
    public Map<String, Integer> unseenCount(@AuthenticationPrincipal Jwt jwt) {
        return Map.of("count", alertService.unseenCount(userId(jwt)));
    }

    @PostMapping("/seen")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markSeen(@AuthenticationPrincipal Jwt jwt) {
        alertService.markSeen(userId(jwt));
    }

    @DeleteMapping("/{alertId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long alertId) {
        alertService.delete(userId(jwt), alertId);
    }

    private static Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
