package com.noemmang.yoofinans.simulation.adapter.in;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// Cuerpo para guardar una simulación con un nombre
public record SaveSimulationRequest(@NotBlank @Size(max = 50) String name, @NotNull SimulationRequest simulation) {
}
