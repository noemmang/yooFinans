package com.noemmang.yoofinans.identity.adapter.out;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// Repositorio Spring Data de la tabla refresh_tokens; solo lo usa el adaptador de este paquete
interface SpringDataRefreshTokenJpa extends JpaRepository<RefreshTokenEntity, Long> {

    // Busca un token por el hash de su valor
    Optional<RefreshTokenEntity> findByTokenHash(String tokenHash);

    // Revoca el token solo si sigue activo; devuelve cuántas filas cambió (1 o 0), lo que lo hace atómico frente a peticiones simultáneas
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update RefreshTokenEntity t set t.revokedAt = :revokedAt where t.id = :id and t.revokedAt is null")
    int revokeIfActive(@Param("id") Long id, @Param("revokedAt") Instant revokedAt);

    // Revoca todos los tokens activos de un usuario y devuelve cuántos eran
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update RefreshTokenEntity t set t.revokedAt = :revokedAt where t.userId = :userId and t.revokedAt is null")
    int revokeAllActiveByUserId(@Param("userId") Long userId, @Param("revokedAt") Instant revokedAt);

    // Borra todos los tokens de un usuario
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from RefreshTokenEntity t where t.userId = :userId")
    void deleteAllOfUser(@Param("userId") Long userId);

    // Borra los caducados; los revocados sin caducar se quedan para detectar reutilizaciones
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from RefreshTokenEntity t where t.expiresAt < :instant")
    int deleteExpiredBefore(@Param("instant") Instant instant);
}
