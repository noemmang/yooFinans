package com.noemmang.yoofinans.simulation.domain;

// Tipos de simulación, cada uno con la clase de sus datos; uno nuevo se añade aquí y en SimulationInput
public enum SimulationType {
    RETIREMENT(RetirementInput.class),
    COMPOUND(CompoundInput.class),
    HOME(HomeInput.class),
    GOAL(GoalInput.class);

    private final Class<? extends SimulationInput> inputClass;

    SimulationType(Class<? extends SimulationInput> inputClass) {
        this.inputClass = inputClass;
    }

    public Class<? extends SimulationInput> inputClass() {
        return inputClass;
    }
}
