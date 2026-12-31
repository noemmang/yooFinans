package com.noemmang.yoofinans.identity.application;

import com.noemmang.yoofinans.identity.domain.PasswordResetToken;
import java.time.Instant;
import java.util.Optional;

// Puerto de persistencia de los enlaces de recuperación
public interface PasswordResetTokenRepository {

    // Guarda un enlace nuevo
    void save(PasswordResetToken token);

    // Busca un enlace por el hash de su valor
    Optional<PasswordResetToken> findByTokenHash(String tokenHash);

    // Indica si el usuario ya pidió un enlace después de ese instante
    boolean existsCreatedAfter(Long userId, Instant instant);

    // Borra el enlace; devuelve false si otra petición ya lo había borrado
    boolean deleteById(Long id);

    // Borra todos los enlaces de un usuario
    void deleteAllByUserId(Long userId);
}
