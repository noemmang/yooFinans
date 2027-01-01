package com.noemmang.yoofinans.identity.adapter.out;

import com.noemmang.yoofinans.identity.application.EmailPreferenceRepository;
import com.noemmang.yoofinans.identity.domain.UserNotFoundException;
import org.springframework.stereotype.Repository;

// Guarda la preferencia en la fila del usuario
@Repository
class JpaEmailPreferenceRepository implements EmailPreferenceRepository {

    private final SpringDataUserJpa jpa;

    JpaEmailPreferenceRepository(SpringDataUserJpa jpa) {
        this.jpa = jpa;
    }

    @Override
    public boolean isEnabled(Long userId) {
        return user(userId).notificationLanguage() != null;
    }

    // La entidad está gestionada: Hibernate escribe el cambio al cerrar la transacción
    @Override
    public void save(Long userId, String language) {
        user(userId).changeNotificationLanguage(language);
    }

    private UserEntity user(Long userId) {
        return jpa.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
    }
}
