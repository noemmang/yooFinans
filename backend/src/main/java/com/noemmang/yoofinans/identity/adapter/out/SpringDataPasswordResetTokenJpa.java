package com.noemmang.yoofinans.identity.adapter.out;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// Repositorio Spring Data de la tabla password_reset_tokens; solo lo usa el adaptador de este paquete
interface SpringDataPasswordResetTokenJpa extends JpaRepository<PasswordResetTokenEntity, Long> {

    // Busca un enlace por el hash de su valor
    Optional<PasswordResetTokenEntity> findByTokenHash(String tokenHash);

    // Indica si el usuario tiene un enlace creado después de ese instante
    boolean existsByUserIdAndCreatedAtAfter(Long userId, Instant createdAt);

    // Borra un enlace y devuelve cuántas filas cambió (1 o 0), lo que lo hace de un solo uso
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from PasswordResetTokenEntity t where t.id = :id")
    int deleteToken(@Param("id") Long id);

    // Borra todos los enlaces de un usuario
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from PasswordResetTokenEntity t where t.userId = :userId")
    void deleteAllOfUser(@Param("userId") Long userId);
}
