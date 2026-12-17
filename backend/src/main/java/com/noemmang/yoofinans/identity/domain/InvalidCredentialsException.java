package com.noemmang.yoofinans.identity.domain;

// Correo o contraseña incorrectos; no se distingue cuál para no revelar qué correos existen
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException() {
        super("Invalid credentials");
    }
}