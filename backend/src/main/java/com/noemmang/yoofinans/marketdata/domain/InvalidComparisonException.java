package com.noemmang.yoofinans.marketdata.domain;

// Se lanza si no se piden 2 o 3 instrumentos distintos
public class InvalidComparisonException extends RuntimeException {

    public InvalidComparisonException() {
        super("A comparison needs 2 or 3 different instruments");
    }
}
