package com.noemmang.yoofinans.simulation.domain;

// Simulación guardada: solo el nombre y los datos; el resultado se recalcula al mostrarla
public record SavedSimulation(Long id, Long userId, String name, SimulationInput input) {

    // Recorta el nombre y exige de 1 a 50 caracteres
    public SavedSimulation {
        name = name.strip();
        Checks.require(!name.isEmpty() && name.length() <= 50 && input != null);
    }
}
