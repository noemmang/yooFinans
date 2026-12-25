package com.noemmang.yoofinans.tax.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

// Escala del ahorro del IRPF (territorio común, parte estatal más autonómica)
public final class SpanishSavingsTax {

    // Límite superior del tramo (null en el último) y tipo en tanto por uno
    private record Bracket(BigDecimal upTo, BigDecimal rate) {
    }

    // Vigente en 2025 y 2026 (artículos 66 y 76 de la Ley 35/2006); un cambio de ley añade otra escala sin tocar esta
    private static final List<Bracket> SCALE_2025 = List.of(
            new Bracket(new BigDecimal("6000"), new BigDecimal("0.19")),
            new Bracket(new BigDecimal("50000"), new BigDecimal("0.21")),
            new Bracket(new BigDecimal("200000"), new BigDecimal("0.23")),
            new Bracket(new BigDecimal("300000"), new BigDecimal("0.27")),
            new Bracket(null, new BigDecimal("0.30")));

    private SpanishSavingsTax() {
    }

    // Indica si la escala aplicada a ese año no está confirmada para él
    public static boolean isProvisional(int year) {
        return year < 2025 || year > 2026;
    }

    // Recibe la base del ahorro y devuelve la cuota progresiva a céntimos; 0 si la base no es positiva
    public static BigDecimal tax(BigDecimal base) {
        BigDecimal total = BigDecimal.ZERO;
        BigDecimal from = BigDecimal.ZERO;
        for (Bracket bracket : SCALE_2025) {
            BigDecimal to = bracket.upTo() == null ? base : base.min(bracket.upTo());
            if (to.compareTo(from) <= 0) {
                break;
            }
            total = total.add(to.subtract(from).multiply(bracket.rate()));
            from = to;
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }
}
