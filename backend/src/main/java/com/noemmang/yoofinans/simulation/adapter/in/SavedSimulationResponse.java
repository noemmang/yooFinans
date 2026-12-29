package com.noemmang.yoofinans.simulation.adapter.in;

import com.noemmang.yoofinans.simulation.domain.SavedSimulation;
import com.noemmang.yoofinans.simulation.domain.SimulationInput;
import com.noemmang.yoofinans.simulation.domain.SimulationResult;
import com.noemmang.yoofinans.simulation.domain.SimulationType;

// Simulación guardada con sus datos y el resultado calculado hoy (sin el id del usuario)
public record SavedSimulationResponse(Long id, String name, SimulationType type, SimulationInput input,
                                      SimulationResult result) {

    static SavedSimulationResponse from(SavedSimulation saved, SimulationResult result) {
        return new SavedSimulationResponse(saved.id(), saved.name(), saved.input().type(), saved.input(), result);
    }
}
