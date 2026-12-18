package com.noemmang.yoofinans.identity.application;

// Par de tokens que recibe el cliente al iniciar sesión o renovarla
public record AuthTokens(AccessToken accessToken, String refreshToken) {
}