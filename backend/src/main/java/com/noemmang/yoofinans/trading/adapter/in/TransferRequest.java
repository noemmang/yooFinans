package com.noemmang.yoofinans.trading.adapter.in;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.LocalDate;

// Traspaso entre fondos: participaciones o porcentaje del origen (solo uno); con fecha es inmediato y sin ella es una orden
public record TransferRequest(@NotNull @Positive Long fromInstrumentId,
                              @NotNull @Positive Long toInstrumentId,
                              @DecimalMin("0.000001") @Digits(integer = 12, fraction = 6) BigDecimal shares,
                              @DecimalMin("0.01") @DecimalMax("100") @Digits(integer = 3, fraction = 2) BigDecimal percent,
                              LocalDate tradeDate) {

    @AssertTrue
    public boolean isOneQuantity() {
        return (shares == null) != (percent == null);
    }
}
