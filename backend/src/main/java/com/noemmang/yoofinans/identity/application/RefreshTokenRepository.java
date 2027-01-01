package com.noemmang.yoofinans.identity.application;

import com.noemmang.yoofinans.identity.domain.RefreshToken;
import java.time.Instant;
import java.util.Optional;

// Puerto de persistencia de refresh tokens
public interface RefreshTokenRepository {

    // Guarda un token nuevo y lo devuelve con id y fecha de alta
    RefreshToken save(RefreshToken token);

    // Busca un token por el hash de su valor
    Optional<RefreshToken> findByTokenHash(String tokenHash);

    // Revoca el token solo si sigue activo; devuelve false si otra petición ya lo había revocado
    boolean revokeIfActive(Long id, Instant revokedAt);

    // Revoca todos los tokens activos de un usuario
    void revokeAllActiveByUserId(Long userId, Instant revokedAt);

    // Borra todos los tokens de un usuario
    void deleteAllByUserId(Long userId);

    // Borra los tokens que caducaron antes de ese instante; devuelve cuántos
    int deleteExpiredBefore(Instant instant);
}