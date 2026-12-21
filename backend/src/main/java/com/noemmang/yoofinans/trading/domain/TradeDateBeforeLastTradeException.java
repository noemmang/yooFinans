package com.noemmang.yoofinans.trading.domain;

// La fecha de ejecución es anterior a la última operación de la cartera; el historial solo avanza
public class TradeDateBeforeLastTradeException extends RuntimeException {

    public TradeDateBeforeLastTradeException() {
        super("Trade date before last trade");
    }
}
