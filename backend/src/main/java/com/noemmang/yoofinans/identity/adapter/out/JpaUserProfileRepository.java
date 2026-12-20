package com.noemmang.yoofinans.identity.adapter.out;

import com.noemmang.yoofinans.identity.application.UserProfileRepository;
import com.noemmang.yoofinans.identity.domain.UserNotFoundException;
import com.noemmang.yoofinans.identity.domain.UserProfile;
import com.noemmang.yoofinans.identity.domain.UsernameAlreadyUsedException;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

// Implementa el puerto del perfil con JPA sobre la tabla users
@Repository
class JpaUserProfileRepository implements UserProfileRepository {

    // Índice único de la migración V7; PostgreSQL lo nombra en el mensaje del error por duplicado
    private static final String USERNAME_INDEX = "uq_users_username";

    private final SpringDataUserJpa jpa;

    JpaUserProfileRepository(SpringDataUserJpa jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<UserProfile> findByUserId(Long userId) {
        return jpa.findById(userId).map(UserEntity::toProfile);
    }

    @Override
    public Optional<Long> findUserIdByUsername(String username) {
        return jpa.findByUsernameIgnoreCase(username).map(entity -> entity.toProfile().userId());
    }

    // Actualiza y fuerza el UPDATE; si dos usuarios eligen el mismo nombre a la vez, el índice único lo detecta aquí; otros errores se relanzan
    @Override
    public UserProfile updateProfile(Long userId, String username, String avatar) {
        UserEntity entity = jpa.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
        entity.updateProfile(username, avatar);
        try {
            return jpa.saveAndFlush(entity).toProfile();
        } catch (DataIntegrityViolationException e) {
            String message = e.getMostSpecificCause().getMessage();
            if (message != null && message.contains(USERNAME_INDEX)) {
                throw new UsernameAlreadyUsedException();
            }
            throw e;
        }
    }
}
