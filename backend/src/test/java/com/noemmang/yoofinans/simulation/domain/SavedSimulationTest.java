package com.noemmang.yoofinans.simulation.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

// Reglas de una simulación guardada: nombre, fechas, instrumentos sin repetir y repartos que suman 100
class SavedSimulationTest {

    private static final LocalDate FROM = LocalDate.of(2026, 1, 1);

    private static SavedSimulation simulation(String name, LocalDate to, SavedSimulation.Weight... weights) {
        return new SavedSimulation(null, 1L, name, new BigDecimal("200"), ContributionFrequency.MONTHLY, FROM, to,
                BigDecimal.ZERO, BigDecimal.ZERO, List.of(weights));
    }

    private static SavedSimulation.Weight weight(long id, String a, String b) {
        return new SavedSimulation.Weight(id, a == null ? null : new BigDecimal(a), b == null ? null : new BigDecimal(b));
    }

    @Test
    void trimsTheNameAndAllowsAnEmptySecondMix() {
        assertEquals("Plan", simulation("  Plan ", null, weight(1, "100", null)).name());
    }

    @Test
    void rejectsMixesThatDoNotAddUpToOneHundred() {
        assertThrows(SimulationException.class, () -> simulation("Plan", null, weight(1, "99", null)));
        assertThrows(SimulationException.class, () -> simulation("Plan", null, weight(1, "100", "50")));
    }

    @Test
    void rejectsBlankNamesReversedDatesAndRepeatedInstruments() {
        assertThrows(SimulationException.class, () -> simulation("  ", null, weight(1, "100", null)));
        assertThrows(SimulationException.class, () -> simulation("Plan", FROM.minusDays(1), weight(1, "100", null)));
        assertThrows(SimulationException.class,
                () -> simulation("Plan", null, weight(1, "50", null), weight(1, "50", null)));
    }
}
