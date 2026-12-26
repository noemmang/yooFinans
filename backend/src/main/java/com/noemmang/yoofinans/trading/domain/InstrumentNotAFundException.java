package com.noemmang.yoofinans.trading.domain;

// Solo los fondos admiten órdenes
public class InstrumentNotAFundException extends RuntimeException {

    public InstrumentNotAFundException() {
        super("Instrument is not a fund");
    }
}
