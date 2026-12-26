package com.noemmang.yoofinans.trading.domain;

// La orden no existe, no es de esa cartera o ya se ejecutó
public class FundOrderNotFoundException extends RuntimeException {

    public FundOrderNotFoundException() {
        super("Order not found");
    }
}
