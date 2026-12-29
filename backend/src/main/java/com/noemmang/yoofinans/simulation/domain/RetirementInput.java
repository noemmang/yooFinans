package com.noemmang.yoofinans.simulation.domain;

import static com.noemmang.yoofinans.simulation.domain.SimulationResult.of;
import static com.noemmang.yoofinans.simulation.domain.SimulationResult.row;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Jubilación: cuánto se tendrá, si se llega a lo que se quiere y a qué edad se podría llegar
public record RetirementInput(Integer currentAge, Integer retirementAge, BigDecimal savings, BigDecimal monthly,
                              BigDecimal annualRate, BigDecimal inflation, BigDecimal withdrawalRate,
                              BigDecimal monthlyIncome, BigDecimal targetAmount) implements SimulationInput {

    private static final int MAX_AGE = 100;

    @Override
    public SimulationType type() {
        return SimulationType.RETIREMENT;
    }

    // El objetivo es opcional y se da como ingreso mensual o como cantidad, no ambos; en euros de hoy
    @Override
    public void validate() {
        Checks.integer(currentAge, 16, 90);
        Checks.integer(retirementAge, currentAge + 1, MAX_AGE);
        Checks.money(savings);
        Checks.money(monthly);
        Checks.number(annualRate, "-50", "50", 4);
        Checks.number(inflation, "-10", "50", 4);
        Checks.number(withdrawalRate, "0.5", "20", 4);
        Checks.require(monthlyIncome == null || targetAmount == null);
        if (monthlyIncome != null) {
            Checks.positiveMoney(monthlyIncome);
        }
        if (targetAmount != null) {
            Checks.positiveMoney(targetAmount);
        }
    }

    @Override
    public SimulationResult calculate(LocalDate today) {
        int years = retirementAge - currentAge;
        BigDecimal capital = Projection.balance(savings, monthly, 1, annualRate, years * 12);
        BigDecimal contributed = Projection.contributed(savings, monthly, 1, years * 12);
        BigDecimal capitalToday = capital.divide(Projection.inflate(BigDecimal.ONE, inflation, years), Projection.MC);
        BigDecimal yearlyShare = withdrawalRate.movePointLeft(2);
        BigDecimal target = targetToday();

        List<SimulationResult.Row> rows = new ArrayList<>();
        rows.add(row("capital", SimulationResult.Unit.MONEY, capital));
        rows.add(row("contributed", SimulationResult.Unit.MONEY, contributed));
        rows.add(row("interest", SimulationResult.Unit.MONEY, capital.subtract(contributed)));
        rows.add(row("capitalToday", SimulationResult.Unit.MONEY, capitalToday));
        rows.add(row("incomeToday", SimulationResult.Unit.MONEY,
                capitalToday.multiply(yearlyShare).divide(BigDecimal.valueOf(12), Projection.MC)));

        int horizon = years;
        if (target != null) {
            BigDecimal needed = Projection.inflate(target, inflation, years);
            Integer reachYears = yearsToReach(target);
            horizon = Math.max(years, reachYears == null ? 0 : reachYears);
            rows.add(row("targetToday", SimulationResult.Unit.MONEY, target));
            rows.add(row("target", SimulationResult.Unit.MONEY, needed));
            rows.add(row("reaches", SimulationResult.Unit.YESNO,
                    capital.compareTo(needed) >= 0 ? BigDecimal.ONE : BigDecimal.ZERO));
            rows.add(row("difference", SimulationResult.Unit.MONEY, capital.subtract(needed)));
            rows.add(row("requiredMonthly", SimulationResult.Unit.MONEY,
                    Projection.requiredMonthly(needed, savings, annualRate, years * 12)));
            rows.add(row("reachAge", SimulationResult.Unit.AGE,
                    of(reachYears == null ? null : currentAge + reachYears)));
        }

        List<SimulationResult.Series> series = new ArrayList<>();
        series.add(new SimulationResult.Series("balance",
                Projection.yearly(savings, monthly, 1, annualRate, horizon)));
        series.add(new SimulationResult.Series("contributed",
                Projection.yearlyContributed(savings, monthly, 1, horizon)));
        if (target != null) {
            List<BigDecimal> targets = new ArrayList<>();
            for (int year = 0; year <= horizon; year++) {
                targets.add(Projection.cents(Projection.inflate(target, inflation, year)));
            }
            series.add(new SimulationResult.Series("target", targets));
        }

        var headline = new SimulationResult.Headline(Projection.cents(capital),
                Projection.cents(capital.subtract(contributed)),
                Projection.percentOf(capital.subtract(contributed), contributed), null);
        return new SimulationResult(headline, List.of(new SimulationResult.Block("retirement", List.of("plan"), rows,
                SimulationResult.Axis.AGE, currentAge, series)));
    }

    // Capital que se quiere en euros de hoy: el indicado o el que permite retirar ese ingreso cada año
    private BigDecimal targetToday() {
        if (monthlyIncome == null) {
            return targetAmount;
        }
        return monthlyIncome.multiply(BigDecimal.valueOf(12))
                .divide(withdrawalRate.movePointLeft(2), Projection.MC);
    }

    // Primer cumpleaños en que el capital cubre el objetivo ya subido con la inflación; null si no antes de los 100
    private Integer yearsToReach(BigDecimal target) {
        for (int year = 0; year <= MAX_AGE - currentAge; year++) {
            if (Projection.balance(savings, monthly, 1, annualRate, year * 12)
                    .compareTo(Projection.inflate(target, inflation, year)) >= 0) {
                return year;
            }
        }
        return null;
    }
}
