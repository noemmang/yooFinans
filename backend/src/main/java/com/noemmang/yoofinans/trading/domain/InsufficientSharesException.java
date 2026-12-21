package com.noemmang.yoofinans.trading.domain;

// La cartera no tiene tantas participaciones del instrumento como se quieren vender
public class InsufficientSharesException extends RuntimeException {

    public InsufficientSharesException() {
        super("Insufficient shares");
    }
}
