package com.noemmang.yoofinans.simulation.domain;

import static com.noemmang.yoofinans.simulation.domain.SimulationResult.dates;
import static com.noemmang.yoofinans.simulation.domain.SimulationResult.of;
import static com.noemmang.yoofinans.simulation.domain.SimulationResult.row;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Vivienda: reunir la entrada (20 % más impuestos) y pagar la hipoteca del 80 % restante
public record HomeInput(BigDecimal price, BigDecimal downPayment, BigDecimal taxPercent, BigDecimal savings,
                        BigDecimal monthlySaving, Integer savingYears, BigDecimal savingRate, BigDecimal mortgageRate,
                        Integer mortgageYears, BigDecimal monthlyPayment, BigDecimal inflation) implements SimulationInput {

    private static final BigDecimal DOWN_SHARE = new BigDecimal("0.20");

    private static final BigDecimal LOAN_SHARE = new BigDecimal("0.80");

    @Override
    public SimulationType type() {
        return SimulationType.HOME;
    }

    // Se da el precio o la entrada, y al menos un enfoque: ahorro, plazo de ahorro, plazo o cuota de la hipoteca
    @Override
    public void validate() {
        Checks.require((price == null) != (downPayment == null));
        Checks.positiveMoney(price != null ? price : downPayment);
        Checks.number(taxPercent, "0", "30", 4);
        Checks.money(savings);
        Checks.inflation(inflation);
        Checks.number(savingRate, "-50", "50", 4);
        if (monthlySaving != null) {
            Checks.money(monthlySaving);
        }
        if (savingYears != null) {
            Checks.integer(savingYears, 1, 60);
        }
        if (mortgageYears != null) {
            Checks.integer(mortgageYears, 1, 50);
        }
        if (monthlyPayment != null) {
            Checks.positiveMoney(monthlyPayment);
        }
        if (mortgageYears != null || monthlyPayment != null) {
            Checks.number(mortgageRate, "0", "50", 4);
        }
        Checks.require(monthlySaving != null || savingYears != null || mortgageYears != null || monthlyPayment != null);
    }

    @Override
    public SimulationResult calculate(LocalDate today) {
        BigDecimal share = DOWN_SHARE.add(taxPercent.movePointLeft(2));
        BigDecimal home = price != null ? Projection.cents(price)
                : downPayment.divide(share, 2, RoundingMode.HALF_UP);
        BigDecimal down = price != null ? Projection.cents(home.multiply(share)) : Projection.cents(downPayment);

        Integer months = monthlySaving == null ? null
                : Projection.monthsToReach(down, savings, monthlySaving, savingRate, inflation);
        List<SimulationResult.Block> blocks = new ArrayList<>();
        blocks.add(deposit(today, home, down, months));
        if (mortgageYears != null || monthlyPayment != null) {
            // El préstamo se calcula sobre el precio que tendrá la vivienda al comprarla
            BigDecimal atPurchase = Projection.inflate(home, inflation, purchaseYears(months));
            blocks.add(mortgage(atPurchase.multiply(LOAN_SHARE).setScale(2, RoundingMode.HALF_UP)));
        }
        return new SimulationResult(new SimulationResult.Headline(down, null, null, months), blocks);
    }

    // Entrada: con lo que se ahorra, cuánto se tarda; con un plazo, cuánto hay que ahorrar al mes
    private SimulationResult.Block deposit(LocalDate today, BigDecimal home, BigDecimal down, Integer months) {
        List<SimulationResult.Row> rows = new ArrayList<>();
        rows.add(row("price", SimulationResult.Unit.MONEY, home));
        rows.add(row("taxes", SimulationResult.Unit.MONEY, home.multiply(taxPercent.movePointLeft(2))));
        rows.add(row("downPayment", SimulationResult.Unit.MONEY, down));
        rows.add(row("missing", SimulationResult.Unit.MONEY, down.subtract(savings).max(BigDecimal.ZERO)));
        if (monthlySaving != null) {
            rows.add(row("months", SimulationResult.Unit.MONTHS, of(months)));
            rows.add(dates("date", months == null ? null : today.plusMonths(months)));
        }
        BigDecimal required = null;
        if (savingYears != null) {
            required = Projection.requiredMonthly(Projection.inflate(down, inflation, savingYears), savings,
                    savingRate, savingYears * 12);
            rows.add(row("requiredMonthly", SimulationResult.Unit.MONEY, required));
        }

        if (inflation != null && (savingYears != null || months != null)) {
            int years = purchaseYears(months);
            rows.add(row("priceAtPurchase", SimulationResult.Unit.MONEY, Projection.inflate(home, inflation, years)));
            rows.add(row("downAtPurchase", SimulationResult.Unit.MONEY, Projection.inflate(down, inflation, years)));
        }

        List<SimulationResult.Series> series = new ArrayList<>();
        if (monthlySaving != null || savingYears != null) {
            int horizon = Math.max(months == null ? 0 : Projection.yearsFor(months),
                    savingYears == null ? 0 : savingYears);
            // Si no se alcanza nunca se dibujan 40 años
            horizon = horizon == 0 ? 40 : horizon;
            if (monthlySaving != null) {
                series.add(new SimulationResult.Series("balance",
                        Projection.yearly(savings, monthlySaving, 1, savingRate, horizon)));
            }
            if (required != null) {
                series.add(new SimulationResult.Series("required",
                        Projection.yearly(savings, required, 1, savingRate, horizon)));
            }
            series.add(new SimulationResult.Series("target",
                    java.util.stream.IntStream.rangeClosed(0, horizon)
                            .mapToObj(year -> Projection.cents(Projection.inflate(down, inflation, year))).toList()));
        }
        return new SimulationResult.Block("deposit", List.of("plan"), rows, SimulationResult.Axis.YEAR,
                today.getYear(), series);
    }

    // Años hasta comprar: el plazo de ahorro elegido o, si no, lo que se tarde; 0 si no se sabe
    private int purchaseYears(Integer months) {
        if (savingYears != null) {
            return savingYears;
        }
        return months == null ? 0 : months / 12;
    }

    // Cuadro de una hipoteca de cuota fija: meses, total pagado y deuda al final de cada año
    private record Loan(BigDecimal payment, Integer months, BigDecimal totalPaid, List<BigDecimal> debt) {
    }

    // Una columna por enfoque: con el plazo sale la cuota y con la cuota sale el plazo
    private SimulationResult.Block mortgage(BigDecimal loan) {
        BigDecimal rate = Projection.monthlyRate(mortgageRate);
        List<String> columns = new ArrayList<>();
        List<Loan> loans = new ArrayList<>();
        if (mortgageYears != null) {
            columns.add("byTerm");
            loans.add(repay(loan, rate, installment(loan, rate, mortgageYears * 12)));
        }
        if (monthlyPayment != null) {
            columns.add("byPayment");
            loans.add(repay(loan, rate, monthlyPayment));
        }
        List<SimulationResult.Row> rows = List.of(
                row("loan", SimulationResult.Unit.MONEY, loans.stream().map(l -> loan).toArray(BigDecimal[]::new)),
                row("payment", SimulationResult.Unit.MONEY,
                        loans.stream().map(Loan::payment).toArray(BigDecimal[]::new)),
                row("months", SimulationResult.Unit.MONTHS,
                        loans.stream().map(l -> of(l.months())).toArray(BigDecimal[]::new)),
                row("totalPaid", SimulationResult.Unit.MONEY,
                        loans.stream().map(Loan::totalPaid).toArray(BigDecimal[]::new)),
                row("totalInterest", SimulationResult.Unit.MONEY, loans.stream()
                        .map(l -> l.totalPaid() == null ? null : l.totalPaid().subtract(loan))
                        .toArray(BigDecimal[]::new)));
        List<SimulationResult.Series> series = new ArrayList<>();
        for (int i = 0; i < columns.size(); i++) {
            if (loans.get(i).months() != null) {
                series.add(new SimulationResult.Series(columns.get(i), loans.get(i).debt()));
            }
        }
        return new SimulationResult.Block("mortgage", columns, rows, SimulationResult.Axis.LOAN_YEAR, 0, series);
    }

    // Cuota que salda el préstamo en esos meses, redondeada hacia arriba al céntimo
    private static BigDecimal installment(BigDecimal loan, BigDecimal rate, int months) {
        if (rate.signum() == 0) {
            return loan.divide(BigDecimal.valueOf(months), 2, RoundingMode.CEILING);
        }
        BigDecimal factor = BigDecimal.ONE.add(rate).pow(months, Projection.MC);
        return loan.multiply(rate).multiply(factor)
                .divide(factor.subtract(BigDecimal.ONE), Projection.MC).setScale(2, RoundingMode.CEILING);
    }

    // Paga mes a mes; la última cuota es solo lo que quede. Sin meses si la cuota no llega a saldarlo en 100 años
    private static Loan repay(BigDecimal loan, BigDecimal rate, BigDecimal payment) {
        BigDecimal debt = loan;
        BigDecimal paid = BigDecimal.ZERO;
        List<BigDecimal> yearly = new ArrayList<>(List.of(loan));
        int month = 0;
        while (debt.signum() > 0 && month < Projection.MAX_MONTHS) {
            BigDecimal owed = Projection.cents(debt.add(debt.multiply(rate, Projection.MC)));
            BigDecimal installment = payment.min(owed);
            debt = owed.subtract(installment);
            paid = paid.add(installment);
            month++;
            if (month % 12 == 0 || debt.signum() == 0) {
                yearly.add(debt);
            }
        }
        boolean settled = debt.signum() == 0;
        return new Loan(payment, settled ? month : null, settled ? paid : null, yearly);
    }
}
