package com.noemmang.yoofinans.simulation.domain;

// Cada cuánto se aporta en una simulación de interés compuesto
public enum ContributionFrequency {
    MONTHLY(1), QUARTERLY(3), ANNUAL(12);

    private final int months;

    ContributionFrequency(int months) {
        this.months = months;
    }

    int months() {
        return months;
    }
}
