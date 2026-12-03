package com.noemmang.yoofinans.instruments.domain;

// Se lanza cuando se pide un instrumento que no existe en el catálogo
public class InstrumentNotFoundException extends RuntimeException {

    public InstrumentNotFoundException(Long id) {
        super("Instrument not found: " + id);
    }
}