package com.noemmang.yoofinans.identity.adapter.out;

import com.noemmang.yoofinans.identity.domain.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.CreationTimestamp;

// Fila de la tabla users; es la entidad JPA, distinta del User de dominio
@Entity
@Table(name = "users")
public class UserEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "email", nullable = false, length = 254)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    // Fecha de alta: la rellena Hibernate al insertar y no cambia nunca
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    // Constructor sin argumentos que exige JPA
    protected UserEntity() {
    }

    // Crea la entidad a partir de un usuario de dominio
    public UserEntity(User user) {
        this.email = user.email();
        this.passwordHash = user.passwordHash();
    }

    // Convierte la fila en un usuario de dominio
    public User toDomain() {
        return new User(id, email, passwordHash, createdAt);
    }
}