package com.noemmang.yoofinans.identity.adapter.out;

import com.noemmang.yoofinans.identity.application.UserRepository;
import com.noemmang.yoofinans.identity.domain.EmailAlreadyRegisteredException;
import com.noemmang.yoofinans.identity.domain.User;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

// Implementa el puerto de usuarios con JPA y traduce entre entidad y dominio
@Repository
class JpaUserRepository implements UserRepository {

    private final SpringDataUserJpa jpa;

    JpaUserRepository(SpringDataUserJpa jpa) {
        this.jpa = jpa;
    }

    @Override
    public boolean existsByEmail(String email) {
        return jpa.existsByEmail(email);
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return jpa.findByEmail(email).map(UserEntity::toDomain);
    }

    @Override
    public Optional<User> findById(Long id) {
        return jpa.findById(id).map(UserEntity::toDomain);
    }

    @Override
    public void updatePasswordHash(Long userId, String passwordHash) {
        jpa.updatePasswordHash(userId, passwordHash);
    }

    @Override
    public void deleteById(Long userId) {
        jpa.deleteUser(userId);
    }

    // Guarda y fuerza el INSERT; si dos registros idénticos coinciden a la vez, la unicidad de la base de datos lo detecta aquí
    @Override
    public User save(User user) {
        try {
            return jpa.saveAndFlush(new UserEntity(user)).toDomain();
        } catch (DataIntegrityViolationException e) {
            throw new EmailAlreadyRegisteredException();
        }
    }
}