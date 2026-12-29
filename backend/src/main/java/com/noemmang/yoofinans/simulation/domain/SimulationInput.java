package com.noemmang.yoofinans.simulation.domain;

import java.time.LocalDate;

// Datos y supuestos que escribe el usuario para un tipo de simulación
public sealed interface SimulationInput permits RetirementInput, CompoundInput, HomeInput, GoalInput {

    SimulationType type();

    // Lanza INVALID_SIMULATION si falta un dato o está fuera de rango
    void validate();

    // Calcula mirando al futuro: la primera aportación es en la fecha dada; los datos ya deben estar validados
    SimulationResult calculate(LocalDate today);
}
