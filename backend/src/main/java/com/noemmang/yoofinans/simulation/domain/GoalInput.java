package com.noemmang.yoofinans.simulation.domain;

import static com.noemmang.yoofinans.simulation.domain.SimulationResult.dates;
import static com.noemmang.yoofinans.simulation.domain.SimulationResult.of;
import static com.noemmang.yoofinans.simulation.domain.SimulationResult.row;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;

// Compara dos planes de ahorro hacia un mismo objetivo (entrada de una casa, un coche, etc.)
public record GoalInput(BigDecimal targetAmount, Plan planA, Plan planB, BigDecimal inflation) implements SimulationInput {

    // Ahorro de partida, aportación mensual e interés de un plan
    public record Plan(BigDecimal initial, BigDecimal monthly, BigDecimal annualRate) {
    }

    @Override
    public SimulationType type() {
        return SimulationType.GOAL;
    }

    @Override
    public void validate() {
        Checks.positiveMoney(targetAmount);
        Checks.inflation(inflation);
        for (Plan plan : new Plan[] {planA, planB}) {
            Checks.require(plan != null);
            Checks.money(plan.initial());
            Checks.money(plan.monthly());
            Checks.number(plan.annualRate(), "-50", "50", 4);
        }
    }

    @Override
    public SimulationResult calculate(LocalDate today) {
        List<Plan> plans = List.of(planA, planB);
        Integer[] months = plans.stream()
                .map(p -> Projection.monthsToReach(targetAmount, p.initial(), p.monthly(), p.annualRate(), inflation))
                .toArray(Integer[]::new);
        Integer fastest = java.util.Arrays.stream(months).filter(Objects::nonNull).min(Integer::compare).orElse(null);
        BigDecimal[] puts = new BigDecimal[2];
        BigDecimal[] targets = new BigDecimal[2];
        for (int i = 0; i < 2; i++) {
            if (months[i] != null) {
                targets[i] = Projection.inflate(targetAmount, inflation, months[i] / 12);
                Plan p = plans.get(i);
                BigDecimal before = Projection.balance(p.initial(), p.monthly(), 1, p.annualRate(), months[i]);
                // Si al final del último mes aún no se llega, cuenta también la aportación que lo completa
                puts[i] = Projection.contributed(p.initial(), p.monthly(), 1,
                        before.compareTo(targets[i]) >= 0 ? months[i] : months[i] + 1);
            }
        }

        List<SimulationResult.Row> rows = new java.util.ArrayList<>(List.of(
                row("monthly", SimulationResult.Unit.MONEY, planA.monthly(), planB.monthly()),
                row("months", SimulationResult.Unit.MONTHS, of(months[0]), of(months[1])),
                dates("date", months[0] == null ? null : today.plusMonths(months[0]),
                        months[1] == null ? null : today.plusMonths(months[1])),
                row("contributed", SimulationResult.Unit.MONEY, puts[0], puts[1]),
                row("extraMonths", SimulationResult.Unit.MONTHS,
                        of(months[0] == null ? null : months[0] - fastest),
                        of(months[1] == null ? null : months[1] - fastest))));
        if (inflation != null) {
            rows.add(row("targetAtDate", SimulationResult.Unit.MONEY, targets[0], targets[1]));
        }

        // El gráfico llega hasta que ambos lo logran; si alguno nunca llega, 40 años
        int horizon = months[0] == null || months[1] == null ? 40
                : Projection.yearsFor(Math.max(months[0], months[1]));
        List<SimulationResult.Series> series = List.of(
                new SimulationResult.Series("a", Projection.yearly(planA.initial(), planA.monthly(), 1,
                        planA.annualRate(), horizon)),
                new SimulationResult.Series("b", Projection.yearly(planB.initial(), planB.monthly(), 1,
                        planB.annualRate(), horizon)),
                new SimulationResult.Series("target", IntStream.rangeClosed(0, horizon)
                        .mapToObj(year -> Projection.cents(Projection.inflate(targetAmount, inflation, year))).toList()));

        return new SimulationResult(
                new SimulationResult.Headline(Projection.cents(targetAmount), null, null, fastest),
                List.of(new SimulationResult.Block("goal", List.of("a", "b"), rows, SimulationResult.Axis.YEAR,
                        today.getYear(), series)));
    }
}
