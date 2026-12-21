package com.noemmang.yoofinans.portfolio.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

// Comisiones de una cartera: importe fijo (en euros) y porcentaje (de 0 a 10) por compra y por venta, que se suman
public record FeeSchedule(BigDecimal buyFixed, BigDecimal buyPercent, BigDecimal sellFixed, BigDecimal sellPercent) {

    public static final BigDecimal MAX_FIXED = new BigDecimal("1000.00");
    public static final BigDecimal MAX_PERCENT = new BigDecimal("10.0000");
    public static final int FIXED_SCALE = 2;
    public static final int PERCENT_SCALE = 4;

    // Sin comisiones: es lo que tiene una cartera recién abierta
    public static final FeeSchedule NONE = new FeeSchedule(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);

    // Valida los cuatro valores (no nulos, dentro del rango y con los decimales permitidos) y los deja con 2 y 4 decimales
    public FeeSchedule {
        buyFixed = normalize(buyFixed, FIXED_SCALE, MAX_FIXED, "Buy fixed fee");
        buyPercent = normalize(buyPercent, PERCENT_SCALE, MAX_PERCENT, "Buy percent fee");
        sellFixed = normalize(sellFixed, FIXED_SCALE, MAX_FIXED, "Sell fixed fee");
        sellPercent = normalize(sellPercent, PERCENT_SCALE, MAX_PERCENT, "Sell percent fee");
    }

    // Comisión de una compra: fijo más porcentaje del importe, con 2 decimales
    public BigDecimal buyFee(BigDecimal grossAmount) {
        return fee(buyFixed, buyPercent, grossAmount);
    }

    // Comisión de una venta: fijo más porcentaje del importe bruto, con 2 decimales
    public BigDecimal sellFee(BigDecimal grossAmount) {
        return fee(sellFixed, sellPercent, grossAmount);
    }

    // Suma el fijo y el porcentaje redondeado a céntimos (mitad hacia arriba)
    private static BigDecimal fee(BigDecimal fixed, BigDecimal percent, BigDecimal grossAmount) {
        BigDecimal variable = grossAmount.multiply(percent).movePointLeft(2).setScale(FIXED_SCALE, RoundingMode.HALF_UP);
        return fixed.add(variable);
    }

    // Comprueba que el valor existe, está entre 0 y el máximo y no tiene más decimales de los permitidos
    private static BigDecimal normalize(BigDecimal value, int scale, BigDecimal max, String label) {
        Objects.requireNonNull(value, label + " is required");
        if (value.signum() < 0 || value.compareTo(max) > 0) {
            throw new IllegalArgumentException(label + " must be between 0 and " + max.stripTrailingZeros().toPlainString());
        }
        if (value.stripTrailingZeros().scale() > scale) {
            throw new IllegalArgumentException(label + " allows at most " + scale + " decimals");
        }
        return value.setScale(scale);
    }
}
