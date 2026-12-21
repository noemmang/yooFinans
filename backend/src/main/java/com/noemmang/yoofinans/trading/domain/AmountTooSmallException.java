package com.noemmang.yoofinans.trading.domain;

// El importe es tan pequeño que no compra ninguna participación o la venta da 0,00 euros
public class AmountTooSmallException extends RuntimeException {

    public AmountTooSmallException() {
        super("Amount too small");
    }
}
