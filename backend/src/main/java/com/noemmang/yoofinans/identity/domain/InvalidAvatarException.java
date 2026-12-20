package com.noemmang.yoofinans.identity.domain;

// La foto no es un JPEG en base64 válido o supera el tamaño máximo
public class InvalidAvatarException extends RuntimeException {

    public InvalidAvatarException() {
        super("Invalid avatar");
    }
}
