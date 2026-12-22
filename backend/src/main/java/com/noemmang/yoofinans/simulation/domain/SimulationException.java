package com.noemmang.yoofinans.simulation.domain;

// Simulación que no se puede calcular; el código es el que devuelve la API
public class SimulationException extends RuntimeException {

    public SimulationException(String code) {
        super(code);
    }
}
