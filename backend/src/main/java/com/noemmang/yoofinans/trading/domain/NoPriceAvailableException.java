package com.noemmang.yoofinans.trading.domain;

// No hay un precio guardado para ejecutar la operación en esa fecha, y los precios nunca se inventan
public class NoPriceAvailableException extends RuntimeException {

    public NoPriceAvailableException() {
        super("No price available");
    }
}
