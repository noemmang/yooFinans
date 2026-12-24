package com.noemmang.yoofinans.portfolio.domain;

import java.time.Instant;

// Cartera virtual de un usuario; id y createdAt son null hasta que se guarda
public record Portfolio(Long id, Long userId, String name, String currency,
                        FeeSchedule fees, Instant createdAt) {

    public static final int MAX_NAME_LENGTH = 50;
    public static final String DEFAULT_CURRENCY = "EUR";

    // Abre una cartera nueva en euros sin comisiones; lanza IllegalArgumentException si el nombre no cumple las reglas
    public static Portfolio open(Long userId, String name) {
        String normalizedName = normalizeName(name);
        if (normalizedName.isEmpty() || normalizedName.length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException("Portfolio name must have between 1 and " + MAX_NAME_LENGTH + " characters");
        }
        return new Portfolio(null, userId, normalizedName, DEFAULT_CURRENCY, FeeSchedule.NONE, null);
    }

    // Devuelve el nombre sin espacios a los lados, que es como se guarda y se compara siempre
    public static String normalizeName(String rawName) {
        return rawName.trim();
    }

    // Devuelve la cartera con otras comisiones
    public Portfolio withFees(FeeSchedule newFees) {
        return new Portfolio(id, userId, name, currency, newFees, createdAt);
    }

}
