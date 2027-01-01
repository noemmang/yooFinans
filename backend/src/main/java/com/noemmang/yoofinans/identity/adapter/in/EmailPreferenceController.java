package com.noemmang.yoofinans.identity.adapter.in;

import com.noemmang.yoofinans.identity.application.EmailPreferenceService;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// Avisos por correo del usuario del token
@RestController
@RequestMapping("/api/users/me/email-notifications")
@Profile("!ingestion")
public class EmailPreferenceController {

    // Respuesta: si los correos están activados
    public record EmailPreferenceResponse(boolean enabled) {
    }

    private final EmailPreferenceService service;

    public EmailPreferenceController(EmailPreferenceService service) {
        this.service = service;
    }

    @GetMapping
    public EmailPreferenceResponse get(@AuthenticationPrincipal Jwt jwt) {
        return new EmailPreferenceResponse(service.isEnabled(Long.valueOf(jwt.getSubject())));
    }

    @PutMapping
    public EmailPreferenceResponse update(@AuthenticationPrincipal Jwt jwt,
                                          @Valid @RequestBody EmailPreferenceRequest request) {
        service.update(Long.valueOf(jwt.getSubject()), request.enabled(), request.language());
        return new EmailPreferenceResponse(request.enabled());
    }
}
