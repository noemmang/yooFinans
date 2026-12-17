package com.noemmang.yoofinans.identity.adapter.out;

import com.noemmang.yoofinans.identity.application.PasswordHasher;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

// Hash de contraseñas con el codificador por defecto de Spring Security, que guarda el algoritmo en el propio hash para poder cambiarlo
@Component
class SpringPasswordHasher implements PasswordHasher {

    private final PasswordEncoder passwordEncoder = PasswordEncoderFactories.createDelegatingPasswordEncoder();

    @Override
    public String hash(String rawPassword) {
        return passwordEncoder.encode(rawPassword);
    }

    @Override
    public boolean matches(String rawPassword, String passwordHash) {
        return passwordEncoder.matches(rawPassword, passwordHash);
    }
}