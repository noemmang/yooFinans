package com.noemmang.yoofinans.identity.adapter.out;

import com.noemmang.yoofinans.identity.domain.RefreshToken;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.CreationTimestamp;

// Fila de la tabla refresh_tokens; es la entidad JPA, distinta del RefreshToken de dominio
@Entity
@Table(name = "refresh_tokens")
public class RefreshTokenEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "token_hash", nullable = false, length = 64)
    private String tokenHash;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    // Fecha de alta: la rellena Hibernate al insertar y no cambia nunca
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    // Constructor sin argumentos que exige JPA
    protected RefreshTokenEntity() {
    }

    // Crea la entidad a partir de un token de dominio nuevo
    public RefreshTokenEntity(RefreshToken token) {
        this.userId = token.userId();
        this.tokenHash = token.tokenHash();
        this.expiresAt = token.expiresAt();
    }

    // Convierte la fila en un token de dominio
    public RefreshToken toDomain() {
        return new RefreshToken(id, userId, tokenHash, expiresAt, revokedAt, createdAt);
    }
}