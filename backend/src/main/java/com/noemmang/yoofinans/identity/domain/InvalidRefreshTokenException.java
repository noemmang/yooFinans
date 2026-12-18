package com.noemmang.yoofinans.identity.domain;

// El refresh token no existe, caducó, ya se usó o su usuario ya no existe; no se distingue la causa
public class InvalidRefreshTokenException extends RuntimeException {

    public InvalidRefreshTokenException() {
        super("Invalid refresh token");
    }
}