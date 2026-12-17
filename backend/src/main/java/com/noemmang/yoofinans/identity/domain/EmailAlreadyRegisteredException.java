package com.noemmang.yoofinans.identity.domain;

// El correo ya pertenece a otro usuario
public class EmailAlreadyRegisteredException extends RuntimeException {

    public EmailAlreadyRegisteredException() {
        super("Email already registered");
    }
}