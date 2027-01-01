package com.noemmang.yoofinans.identity.adapter.out;

import com.noemmang.yoofinans.identity.domain.User;
import com.noemmang.yoofinans.identity.domain.UserProfile;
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

    // Nombre de usuario opcional; la base lo impone único sin distinguir mayúsculas
    @Column(name = "username", length = 30)
    private String username;

    // Foto opcional: JPEG pequeño como data URL en base64 (sin almacenamiento de ficheros)
    @Column(name = "avatar", length = 30000)
    private String avatar;

    // Idioma de los avisos por correo ('es' o 'en'); null si están desactivados
    @Column(name = "notification_language", length = 2)
    private String notificationLanguage;

    // Fecha de alta: la rellena Hibernate al insertar y no cambia nunca
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    // Constructor sin argumentos que exige JPA
    protected UserEntity() {
    }

    // Crea la entidad a partir de un usuario de dominio (sin perfil: se rellena después)
    public UserEntity(User user) {
        this.email = user.email();
        this.passwordHash = user.passwordHash();
    }

    // Convierte la fila en un usuario de dominio
    public User toDomain() {
        return new User(id, email, passwordHash, createdAt);
    }

    // Convierte la fila en el perfil de dominio
    public UserProfile toProfile() {
        return new UserProfile(id, email, username, avatar);
    }

    String email() {
        return email;
    }

    String notificationLanguage() {
        return notificationLanguage;
    }

    // Activa los avisos en un idioma o, con null, los desactiva
    void changeNotificationLanguage(String language) {
        this.notificationLanguage = language;
    }

    // Cambia nombre de usuario y foto
    public void updateProfile(String username, String avatar) {
        this.username = username;
        this.avatar = avatar;
    }
}
