package com.noemmang.yoofinans.identity.domain;

import java.time.Instant;
import java.util.Locale;

// Usuario registrado; id y createdAt son null hasta que se guarda
public record User(Long id, String email, String passwordHash, Instant createdAt) {

    // Devuelve el correo sin espacios y en minúsculas, que es como se guarda y se compara siempre
    public static String normalizeEmail(String rawEmail) {
        return rawEmail.trim().toLowerCase(Locale.ROOT);
    }
}