package com.noemmang.yoofinans.portfolio.domain;

import java.math.BigDecimal;
import java.time.Instant;

// Cartera virtual de un usuario; id y createdAt son null hasta que se guarda
public record Portfolio(Long id, Long userId, String name, String currency, BigDecimal initialCash,
                        BigDecimal cashBalance, Instant createdAt) {

    public static final int MAX_NAME_LENGTH = 50;
    public static final BigDecimal MAX_INITIAL_CASH = new BigDecimal("10000000.00");
    public static final String DEFAULT_CURRENCY = "EUR";

    // Abre una cartera nueva en euros con el saldo igual al inicial; lanza IllegalArgumentException si el nombre o el importe no cumplen las reglas
    public static Portfolio open(Long userId, String name, BigDecimal initialCash) {
        String normalizedName = normalizeName(name);
        if (normalizedName.isEmpty() || normalizedName.length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException("Portfolio name must have between 1 and " + MAX_NAME_LENGTH + " characters");
        }
        if (initialCash.scale() > 2) {
            throw new IllegalArgumentException("Initial cash allows at most 2 decimals");
        }
        BigDecimal cash = initialCash.setScale(2);
        if (cash.signum() <= 0 || cash.compareTo(MAX_INITIAL_CASH) > 0) {
            throw new IllegalArgumentException("Initial cash must be between 0.01 and " + MAX_INITIAL_CASH);
        }
        return new Portfolio(null, userId, normalizedName, DEFAULT_CURRENCY, cash, cash, null);
    }

    // Devuelve el nombre sin espacios a los lados, que es como se guarda y se compara siempre
    public static String normalizeName(String rawName) {
        return rawName.trim();
    }
}