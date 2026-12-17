package com.noemmang.yoofinans.identity.domain;

// La contraseña supera el máximo que admite el algoritmo de hash (72 bytes)
public class PasswordTooLongException extends RuntimeException {

    public PasswordTooLongException() {
        super("Password too long");
    }
}