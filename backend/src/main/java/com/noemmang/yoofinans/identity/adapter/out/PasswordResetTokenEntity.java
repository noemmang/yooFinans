package com.noemmang.yoofinans.identity.adapter.out;

import com.noemmang.yoofinans.identity.domain.PasswordResetToken;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

// Fila de la tabla password_reset_tokens
@Entity
@Table(name = "password_reset_tokens")
public class PasswordResetTokenEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "token_hash", nullable = false, length = 64)
    private String tokenHash;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    // Constructor sin argumentos que exige JPA
    protected PasswordResetTokenEntity() {
    }

    // Crea la entidad a partir de un enlace de dominio nuevo
    public PasswordResetTokenEntity(PasswordResetToken token) {
        this.userId = token.userId();
        this.tokenHash = token.tokenHash();
        this.expiresAt = token.expiresAt();
        this.createdAt = token.createdAt();
    }

    // Convierte la fila en un enlace de dominio
    public PasswordResetToken toDomain() {
        return new PasswordResetToken(id, userId, tokenHash, expiresAt, createdAt);
    }
}
