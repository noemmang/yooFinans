package com.noemmang.yoofinans.identity.application;

import com.noemmang.yoofinans.identity.domain.User;

// Puerto de emisión de tokens de acceso
public interface AccessTokenIssuer {

    // Emite un token de acceso para el usuario
    AccessToken issue(User user);
}