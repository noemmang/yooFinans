package com.noemmang.yoofinans.identity.domain;

import java.time.Instant;

// Enlace pendiente para restablecer la contraseña; id es null hasta que se guarda
public record PasswordResetToken(Long id, Long userId, String tokenHash, Instant expiresAt, Instant createdAt) {

    // Indica si el enlace ya no vale en ese instante
    public boolean isExpiredAt(Instant now) {
        return !now.isBefore(expiresAt);
    }
}
