package com.noemmang.yoofinans.identity.adapter.in;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

// Cuerpo de PUT /api/users/me/email-notifications: si se quieren y en qué idioma
public record EmailPreferenceRequest(@NotNull Boolean enabled, @NotNull @Pattern(regexp = "es|en") String language) {
}
