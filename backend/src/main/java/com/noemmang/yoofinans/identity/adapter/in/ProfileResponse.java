package com.noemmang.yoofinans.identity.adapter.in;

import com.noemmang.yoofinans.identity.domain.UserProfile;

// Perfil del usuario autenticado; username y avatar son null mientras no los elija
public record ProfileResponse(Long id, String email, String username, String avatar) {

    // Convierte un perfil de dominio en su respuesta
    static ProfileResponse from(UserProfile profile) {
        return new ProfileResponse(profile.userId(), profile.email(), profile.username(), profile.avatar());
    }
}
