package com.noemmang.yoofinans.trading.domain;

// Pasada la hora límite la orden ya no se puede anular
public class OrderNotCancellableException extends RuntimeException {

    public OrderNotCancellableException() {
        super("Order can no longer be cancelled");
    }
}
