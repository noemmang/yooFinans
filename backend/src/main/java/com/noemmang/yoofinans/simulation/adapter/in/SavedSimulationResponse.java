package com.noemmang.yoofinans.simulation.adapter.in;

import com.noemmang.yoofinans.simulation.domain.ContributionFrequency;
import com.noemmang.yoofinans.simulation.domain.SavedSimulation;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

// Simulación guardada para la API (sin el id del usuario)
public record SavedSimulationResponse(Long id, String name, BigDecimal amount, ContributionFrequency frequency,
                                      LocalDate from, LocalDate to, BigDecimal feeFixed, BigDecimal feePercent,
                                      List<SavedSimulation.Weight> weights) {

    static SavedSimulationResponse from(SavedSimulation s) {
        return new SavedSimulationResponse(s.id(), s.name(), s.amount(), s.frequency(), s.from(), s.to(),
                s.feeFixed(), s.feePercent(), s.weights());
    }
}
