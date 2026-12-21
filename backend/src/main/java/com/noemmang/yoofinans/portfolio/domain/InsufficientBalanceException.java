package com.noemmang.yoofinans.portfolio.domain;

// El saldo de la cartera no alcanza para pagar la operación
public class InsufficientBalanceException extends RuntimeException {

    public InsufficientBalanceException() {
        super("Insufficient balance");
    }
}
