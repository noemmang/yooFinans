package com.noemmang.yoofinans.identity.application;

// Token de acceso emitido y los segundos que dura
public record AccessToken(String value, long expiresInSeconds) {
}