package com.noemmang.yoofinans.trading.domain;

// La divisa del precio no coincide con la de la cartera; por ahora no hay conversión
public class CurrencyMismatchException extends RuntimeException {

    public CurrencyMismatchException() {
        super("Currency mismatch");
    }
}
