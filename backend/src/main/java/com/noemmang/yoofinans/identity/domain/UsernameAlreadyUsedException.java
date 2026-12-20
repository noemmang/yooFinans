package com.noemmang.yoofinans.identity.domain;

// El nombre de usuario ya pertenece a otro usuario
public class UsernameAlreadyUsedException extends RuntimeException {

    public UsernameAlreadyUsedException() {
        super("Username already used");
    }
}
