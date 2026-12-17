package com.noemmang.yoofinans.identity.adapter.in;

import com.noemmang.yoofinans.identity.application.AccessToken;

// Respuesta del login: el token, su tipo y los segundos que dura
public record TokenResponse(String accessToken, String tokenType, long expiresInSeconds) {

    // Convierte el token emitido en su respuesta
    static TokenResponse from(AccessToken token) {
        return new TokenResponse(token.value(), "Bearer", token.expiresInSeconds());
    }
}