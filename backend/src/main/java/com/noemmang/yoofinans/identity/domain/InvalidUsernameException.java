package com.noemmang.yoofinans.identity.domain;

// El nombre de usuario no cumple el formato (3 a 30 letras, números, punto, guion o guion bajo)
public class InvalidUsernameException extends RuntimeException {

    public InvalidUsernameException() {
        super("Invalid username");
    }
}
