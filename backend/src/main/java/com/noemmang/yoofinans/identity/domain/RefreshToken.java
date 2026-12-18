package com.noemmang.yoofinans.identity.domain;

import java.time.Instant;

// Refresh token guardado: solo su hash, nunca el valor que recibe el cliente; revokedAt es null mientras sigue activo
public record RefreshToken(Long id, Long userId, String tokenHash, Instant expiresAt, Instant revokedAt,
                           Instant createdAt) {

    // Indica si el token ya se usó, se cerró la sesión o se revocó por reutilización
    public boolean isRevoked() {
        return revokedAt != null;
    }

    // Indica si el token ya había caducado en ese instante
    public boolean isExpiredAt(Instant moment) {
        return !expiresAt.isAfter(moment);
    }
}