package com.noemmang.yoofinans.trading.domain;

// El precio de esa fecha está marcado como sospechoso y no se usa para operar
public class PriceNotReliableException extends RuntimeException {

    public PriceNotReliableException() {
        super("Price not reliable");
    }
}
