package com.noemmang.yoofinans.simulation.adapter.in;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Cuerpo de PUT /api/simulations/{id}/name: el nombre nuevo
public record RenameSimulationRequest(@NotBlank @Size(max = 50) String name) {
}
