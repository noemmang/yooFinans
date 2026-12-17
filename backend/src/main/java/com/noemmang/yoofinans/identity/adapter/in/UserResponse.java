package com.noemmang.yoofinans.identity.adapter.in;

import com.noemmang.yoofinans.identity.domain.User;

// Datos públicos de un usuario; nunca incluye el hash de la contraseña
public record UserResponse(Long id, String email) {

    // Convierte un usuario de dominio en su respuesta
    static UserResponse from(User user) {
        return new UserResponse(user.id(), user.email());
    }
}