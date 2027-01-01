package com.noemmang.yoofinans.simulation.domain;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

// Matemática común: capitalización mensual (interés anual / 12) y aportaciones al principio de cada periodo
final class Projection {

    static final MathContext MC = MathContext.DECIMAL128;

    // Horizonte máximo de cualquier cálculo: 100 años
    static final int MAX_MONTHS = 1200;

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private Projection() {
    }

    static BigDecimal monthlyRate(BigDecimal annualPercent) {
        return annualPercent.divide(new BigDecimal("1200"), MC);
    }

    // Saldo tras los meses indicados, sin redondear a céntimos
    static BigDecimal balance(BigDecimal initial, BigDecimal contribution, int period, BigDecimal annualRate,
                              int months) {
        BigDecimal growth = BigDecimal.ONE.add(monthlyRate(annualRate));
        BigDecimal balance = initial;
        for (int month = 0; month < months; month++) {
            if (month % period == 0) {
                balance = balance.add(contribution);
            }
            balance = balance.multiply(growth, MC);
        }
        return balance;
    }

    // Lo puesto por el usuario en esos meses: el ahorro inicial más las aportaciones ya hechas
    static BigDecimal contributed(BigDecimal initial, BigDecimal contribution, int period, int months) {
        int times = (months + period - 1) / period;
        return initial.add(contribution.multiply(BigDecimal.valueOf(times)));
    }

    // Meses hasta llegar al objetivo (en euros de hoy, sube cada año con la inflación); null si no llega en 100 años
    static Integer monthsToReach(BigDecimal target, BigDecimal initial, BigDecimal monthly, BigDecimal annualRate,
                                 BigDecimal inflation) {
        if (initial.compareTo(target) >= 0) {
            return 0;
        }
        BigDecimal growth = BigDecimal.ONE.add(monthlyRate(annualRate));
        BigDecimal balance = initial;
        for (int month = 0; month < MAX_MONTHS; month++) {
            balance = balance.add(monthly);
            if (balance.compareTo(inflate(target, inflation, month / 12)) >= 0) {
                return month;
            }
            balance = balance.multiply(growth, MC);
            if (balance.compareTo(inflate(target, inflation, (month + 1) / 12)) >= 0) {
                return month + 1;
            }
        }
        return null;
    }

    // Aportación mensual, redondeada hacia arriba, para llegar al objetivo en esos meses
    static BigDecimal requiredMonthly(BigDecimal target, BigDecimal initial, BigDecimal annualRate, int months) {
        BigDecimal missing = target.subtract(balance(initial, BigDecimal.ZERO, 1, annualRate, months));
        BigDecimal perEuro = balance(BigDecimal.ZERO, BigDecimal.ONE, 1, annualRate, months);
        return missing.signum() <= 0 ? BigDecimal.ZERO : missing.divide(perEuro, MC).setScale(2, RoundingMode.CEILING);
    }

    // Saldo a céntimos al empezar y al final de cada año
    static List<BigDecimal> yearly(BigDecimal initial, BigDecimal contribution, int period, BigDecimal annualRate,
                                   int years) {
        List<BigDecimal> values = new ArrayList<>();
        for (int year = 0; year <= years; year++) {
            values.add(cents(balance(initial, contribution, period, annualRate, year * 12)));
        }
        return values;
    }

    static List<BigDecimal> yearlyContributed(BigDecimal initial, BigDecimal contribution, int period, int years) {
        List<BigDecimal> values = new ArrayList<>();
        for (int year = 0; year <= years; year++) {
            values.add(cents(contributed(initial, contribution, period, year * 12)));
        }
        return values;
    }

    // Importe de hoy llevado a dentro de unos años con la inflación anual
    static BigDecimal inflate(BigDecimal amount, BigDecimal inflation, int years) {
        if (inflation == null) {
            return amount;
        }
        return amount.multiply(BigDecimal.ONE.add(inflation.divide(HUNDRED, MC)).pow(years, MC), MC);
    }

    // Años enteros que cubren esos meses, al menos uno para poder dibujarlos
    static int yearsFor(int months) {
        return Math.max(1, (months + 11) / 12);
    }

    static BigDecimal cents(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    // Parte sobre el total en porcentaje; 0 si el total es 0
    static BigDecimal percentOf(BigDecimal part, BigDecimal total) {
        return total.signum() == 0 ? cents(BigDecimal.ZERO)
                : part.multiply(HUNDRED).divide(total, 2, RoundingMode.HALF_UP);
    }
}
