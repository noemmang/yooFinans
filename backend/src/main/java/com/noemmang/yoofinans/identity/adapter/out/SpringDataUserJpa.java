package com.noemmang.yoofinans.identity.adapter.out;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

// Repositorio Spring Data de la tabla users; solo lo usan los adaptadores de este paquete
interface SpringDataUserJpa extends JpaRepository<UserEntity, Long> {

    // Indica si existe un usuario con ese correo
    boolean existsByEmail(String email);

    // Busca un usuario por correo
    Optional<UserEntity> findByEmail(String email);

    // Busca un usuario por nombre de usuario sin distinguir mayúsculas
    Optional<UserEntity> findByUsernameIgnoreCase(String username);
}
