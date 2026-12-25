package com.noemmang.yoofinans.simulation.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Function;

// Configuración de simulación guardada por un usuario, con uno o dos repartos
public record SavedSimulation(Long id, Long userId, String name, BigDecimal amount, ContributionFrequency frequency,
                              LocalDate from, LocalDate to, BigDecimal feeFixed, BigDecimal feePercent,
                              List<Weight> weights) {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    // Porcentaje de un instrumento en A y en B; null significa que no entra en ese reparto
    public record Weight(Long instrumentId, BigDecimal a, BigDecimal b) {
    }

    // Recorta el nombre y rechaza fechas al revés, instrumentos repetidos o repartos que no sumen 100
    public SavedSimulation {
        name = name.strip();
        weights = List.copyOf(weights);
        BigDecimal totalA = total(weights, Weight::a);
        BigDecimal totalB = total(weights, Weight::b);
        if (name.isEmpty() || name.length() > 50
                || (to != null && to.isBefore(from))
                || weights.stream().map(Weight::instrumentId).distinct().count() != weights.size()
                || totalA.compareTo(HUNDRED) != 0
                || (totalB.signum() != 0 && totalB.compareTo(HUNDRED) != 0)) {
            throw new SimulationException("INVALID_SIMULATION");
        }
    }

    private static BigDecimal total(List<Weight> weights, Function<Weight, BigDecimal> side) {
        return weights.stream().map(side).filter(p -> p != null).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
