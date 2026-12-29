package com.noemmang.yoofinans.simulation.adapter.in;

import com.noemmang.yoofinans.simulation.domain.CompoundInput;
import com.noemmang.yoofinans.simulation.domain.GoalInput;
import com.noemmang.yoofinans.simulation.domain.HomeInput;
import com.noemmang.yoofinans.simulation.domain.RetirementInput;
import com.noemmang.yoofinans.simulation.domain.SimulationException;
import com.noemmang.yoofinans.simulation.domain.SimulationInput;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

// Datos de una simulación: se rellena solo el campo del tipo elegido
public record SimulationRequest(RetirementInput retirement, CompoundInput compound, HomeInput home, GoalInput goal) {

    // Lanza INVALID_SIMULATION si no llega exactamente un tipo
    SimulationInput input() {
        List<SimulationInput> present = Stream.<SimulationInput>of(retirement, compound, home, goal)
                .filter(Objects::nonNull).toList();
        if (present.size() != 1) {
            throw new SimulationException("INVALID_SIMULATION");
        }
        return present.getFirst();
    }
}
