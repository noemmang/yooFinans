package com.noemmang.yoofinans.simulation.domain;

import static com.noemmang.yoofinans.simulation.domain.SimulationResult.row;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Interés compuesto, con hasta 2 variaciones opcionales en puntos sobre el interés base e inflación opcional
public record CompoundInput(BigDecimal initial, BigDecimal contribution, ContributionFrequency frequency,
                            BigDecimal annualRate, Integer years, BigDecimal variation1,
                            BigDecimal variation2, BigDecimal inflation) implements SimulationInput {

    @Override
    public SimulationType type() {
        return SimulationType.COMPOUND;
    }

    @Override
    public void validate() {
        Checks.money(initial);
        Checks.money(contribution);
        Checks.require(frequency != null);
        Checks.number(annualRate, "-50", "50", 4);
        Checks.integer(years, 1, 60);
        Checks.inflation(inflation);
        for (BigDecimal variation : new BigDecimal[] {variation1, variation2}) {
            if (variation != null) {
                Checks.number(variation, "-100", "100", 4);
                Checks.number(annualRate.add(variation), "-50", "50", 4);
            }
        }
    }

    @Override
    public SimulationResult calculate(LocalDate today) {
        List<String> columns = new ArrayList<>(List.of("base"));
        List<BigDecimal> rates = new ArrayList<>(List.of(annualRate));
        if (variation1 != null) {
            columns.add("variation1");
            rates.add(annualRate.add(variation1));
        }
        if (variation2 != null) {
            columns.add("variation2");
            rates.add(annualRate.add(variation2));
        }
        int period = frequency.months();
        BigDecimal put = Projection.contributed(initial, contribution, period, years * 12);
        BigDecimal[] finals = rates.stream()
                .map(rate -> Projection.balance(initial, contribution, period, rate, years * 12))
                .toArray(BigDecimal[]::new);
        BigDecimal[] puts = rates.stream().map(rate -> put).toArray(BigDecimal[]::new);
        BigDecimal[] interests = java.util.Arrays.stream(finals).map(v -> v.subtract(put)).toArray(BigDecimal[]::new);

        List<SimulationResult.Row> rows = new ArrayList<>();
        rows.add(row("annualRate", SimulationResult.Unit.PERCENT, rates.toArray(BigDecimal[]::new)));
        rows.add(row("finalValue", SimulationResult.Unit.MONEY, finals));
        rows.add(row("contributed", SimulationResult.Unit.MONEY, puts));
        rows.add(row("interest", SimulationResult.Unit.MONEY, interests));
        if (columns.size() > 1) {
            rows.add(row("versusBase", SimulationResult.Unit.MONEY,
                    java.util.Arrays.stream(finals).map(v -> v.subtract(finals[0])).toArray(BigDecimal[]::new)));
        }

        if (inflation != null) {
            rows.add(row("finalValueToday", SimulationResult.Unit.MONEY,
                    java.util.Arrays.stream(finals).map(v -> today(v, years)).toArray(BigDecimal[]::new)));
        }

        List<SimulationResult.Series> series = new ArrayList<>();
        for (int i = 0; i < columns.size(); i++) {
            series.add(new SimulationResult.Series(columns.get(i),
                    Projection.yearly(initial, contribution, period, rates.get(i), years)));
        }
        series.add(new SimulationResult.Series("contributed",
                Projection.yearlyContributed(initial, contribution, period, years)));
        if (inflation != null) {
            series.add(new SimulationResult.Series("real", java.util.stream.IntStream.rangeClosed(0, years)
                    .mapToObj(year -> Projection.cents(today(
                            Projection.balance(initial, contribution, period, annualRate, year * 12), year)))
                    .toList()));
        }

        var headline = new SimulationResult.Headline(Projection.cents(finals[0]), Projection.cents(interests[0]),
                Projection.percentOf(interests[0], put), null);
        return new SimulationResult(headline, List.of(new SimulationResult.Block("compound", columns, rows,
                SimulationResult.Axis.YEAR, today.getYear(), series)));
    }

    // Importe de dentro de unos años expresado en euros de hoy
    private BigDecimal today(BigDecimal amount, int year) {
        return amount.divide(Projection.inflate(BigDecimal.ONE, inflation, year), Projection.MC);
    }
}
