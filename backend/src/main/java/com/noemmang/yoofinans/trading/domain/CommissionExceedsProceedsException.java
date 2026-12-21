package com.noemmang.yoofinans.trading.domain;

// La comisión de la venta es mayor que el importe que se vende
public class CommissionExceedsProceedsException extends RuntimeException {

    public CommissionExceedsProceedsException() {
        super("Commission exceeds proceeds");
    }
}
