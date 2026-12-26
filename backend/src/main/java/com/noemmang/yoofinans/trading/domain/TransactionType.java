package com.noemmang.yoofinans.trading.domain;

// Tipo de operación: compra, venta y las dos patas de un traspaso entre fondos (salida y entrada)
public enum TransactionType {
    BUY,
    SELL,
    TRANSFER_OUT,
    TRANSFER_IN;

    // Indica si la operación suma participaciones a la posición
    public boolean addsShares() {
        return this == BUY || this == TRANSFER_IN;
    }
}
