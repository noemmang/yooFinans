package com.noemmang.yoofinans.trading.domain;

// Un fondo sin fecha no se opera al momento: hay que dar una orden
public class FundRequiresOrderException extends RuntimeException {

    public FundRequiresOrderException() {
        super("Fund requires an order");
    }
}
