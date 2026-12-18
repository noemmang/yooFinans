package com.noemmang.yoofinans.identity.adapter.in;

import com.noemmang.yoofinans.identity.application.AuthTokens;

// Respuesta de login y refresh: access token, refresh token, tipo y segundos que dura el access token
public record TokenResponse(String accessToken, String refreshToken, String tokenType, long expiresInSeconds) {

    // Convierte el par de tokens emitido en su respuesta
    static TokenResponse from(AuthTokens tokens) {
        return new TokenResponse(tokens.accessToken().value(), tokens.refreshToken(), "Bearer",
                tokens.accessToken().expiresInSeconds());
    }
}