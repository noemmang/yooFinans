package com.noemmang.yoofinans.identity.adapter.in;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// Cuerpo de POST /api/auth/password/forgot; el idioma es el del correo que se envía
public record ForgotPasswordRequest(@NotBlank @Email @Size(max = 254) String email,
                                    @NotBlank @Pattern(regexp = "es|en") String language) {
}
