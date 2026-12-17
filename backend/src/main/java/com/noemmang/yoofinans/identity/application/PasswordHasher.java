package com.noemmang.yoofinans.identity.application;

// Puerto de hash de contraseñas
public interface PasswordHasher {

    // Devuelve el hash de una contraseña en claro
    String hash(String rawPassword);

    // Indica si la contraseña en claro corresponde a ese hash
    boolean matches(String rawPassword, String passwordHash);
}