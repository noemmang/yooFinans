package com.noemmang.yoofinans.identity.application;

import com.noemmang.yoofinans.identity.domain.User;
import java.util.Optional;

// Puerto de persistencia de usuarios
public interface UserRepository {

    // Indica si ya hay un usuario con ese correo (ya normalizado)
    boolean existsByEmail(String email);

    // Busca un usuario por su correo (ya normalizado)
    Optional<User> findByEmail(String email);

    // Busca un usuario por su id
    Optional<User> findById(Long id);

    // Guarda un usuario nuevo y lo devuelve con id y fecha; lanza EmailAlreadyRegisteredException si el correo ya existe
    User save(User user);
}