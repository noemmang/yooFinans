package com.noemmang.yoofinans.identity.adapter.out;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// Repositorio Spring Data de la tabla users; solo lo usan los adaptadores de este paquete
interface SpringDataUserJpa extends JpaRepository<UserEntity, Long> {

    // Indica si existe un usuario con ese correo
    boolean existsByEmail(String email);

    // Busca un usuario por correo
    Optional<UserEntity> findByEmail(String email);

    // Busca un usuario por nombre de usuario sin distinguir mayúsculas
    Optional<UserEntity> findByUsernameIgnoreCase(String username);

    // Cambia solo el hash de la contraseña
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update UserEntity u set u.passwordHash = :passwordHash where u.id = :id")
    void updatePasswordHash(@Param("id") Long id, @Param("passwordHash") String passwordHash);

    // Borrado directo: las cascadas las hace PostgreSQL
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from UserEntity u where u.id = :id")
    void deleteUser(@Param("id") Long id);
}
