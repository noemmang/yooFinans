package com.noemmang.yoofinans.simulation.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

// Cubre la entrada (20 % más impuestos), su cálculo inverso, el ahorro y la hipoteca
class HomeInputTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 1, 15);

    private static BigDecimal n(String value) {
        return new BigDecimal(value);
    }

    private static BigDecimal cell(SimulationResult.Block block, String code) {
        return block.rows().stream().filter(r -> r.code().equals(code)).findFirst().orElseThrow()
                .cells().getFirst().number();
    }

    private static HomeInput input(BigDecimal price, BigDecimal down, BigDecimal saving, Integer years,
                                   BigDecimal payment) {
        return new HomeInput(price, down, n("10"), n("0"), saving, null, n("0"), n("0"), years, payment, null);
    }

    @Test
    void raisesThePriceWithInflationUntilThePurchase() {
        var rows = new HomeInput(n("100000"), null, n("10"), n("0"), null, 2, n("0"), null, null, null, n("10"))
                .calculate(LocalDate.of(2026, 1, 15)).blocks().getFirst().rows();

        assertEquals(n("121000.00"), rows.get(rows.size() - 2).cells().getFirst().number());
        assertEquals(n("36300.00"), rows.getLast().cells().getFirst().number());
    }

    @Test
    void downPaymentIsTwentyPercentPlusTaxes() {
        var result = input(n("200000"), null, n("1000"), null, null).calculate(TODAY);

        assertEquals(n("60000.00"), result.headline().value());
        assertEquals(59, result.headline().months());
    }

    @Test
    void worksOutThePriceFromTheDownPayment() {
        var result = input(null, n("60000"), n("1000"), null, null).calculate(TODAY);

        assertEquals(n("200000.00"), cell(result.blocks().getFirst(), "price"));
    }

    @Test
    void financesEightyPercentOverTheTerm() {
        var mortgage = input(n("150000"), null, null, 10, null).calculate(TODAY).blocks().get(1);

        assertEquals(n("120000.00"), cell(mortgage, "loan"));
        assertEquals(n("1000.00"), cell(mortgage, "payment"));
        assertEquals(n("120"), cell(mortgage, "months"));
    }

    @Test
    void leavesTheTermEmptyWhenThePaymentNeverCoversTheInterest() {
        var input = new HomeInput(n("150000"), null, n("10"), n("0"), null, null, n("0"), n("12"), null, n("100"), null);

        assertNull(cell(input.calculate(TODAY).blocks().get(1), "months"));
    }

    @Test
    void needsExactlyOneOfPriceOrDownPayment() {
        assertThrows(SimulationException.class, () -> input(n("1"), n("1"), n("1"), null, null).validate());
        assertThrows(SimulationException.class, () -> input(null, null, n("1"), null, null).validate());
    }
}
