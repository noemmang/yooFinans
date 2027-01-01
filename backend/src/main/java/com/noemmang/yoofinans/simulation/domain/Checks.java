package com.noemmang.yoofinans.simulation.domain;

import java.math.BigDecimal;

// Validaciones comunes de los datos de una simulación
final class Checks {

    private Checks() {
    }

    static void require(boolean condition) {
        if (!condition) {
            throw new SimulationException("INVALID_SIMULATION");
        }
    }

    // Importe obligatorio de 0 a 10.000.000 con 2 decimales como máximo
    static void money(BigDecimal value) {
        number(value, "0", "10000000", 2);
    }

    static void positiveMoney(BigDecimal value) {
        number(value, "0.01", "10000000", 2);
    }

    // Número obligatorio dentro de un rango y sin más decimales de los indicados
    static void number(BigDecimal value, String min, String max, int decimals) {
        require(value != null && value.compareTo(new BigDecimal(min)) >= 0 && value.compareTo(new BigDecimal(max)) <= 0
                && value.stripTrailingZeros().scale() <= decimals);
    }

    // La inflación es opcional; si llega, con el mismo rango que en la jubilación
    static void inflation(BigDecimal value) {
        if (value != null) {
            number(value, "-10", "50", 4);
        }
    }

    static void integer(Integer value, int min, int max) {
        require(value != null && value >= min && value <= max);
    }
}
