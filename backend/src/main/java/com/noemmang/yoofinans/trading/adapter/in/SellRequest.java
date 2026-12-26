package com.noemmang.yoofinans.trading.adapter.in;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.LocalDate;

// Cuerpo de POST .../transactions/sell: instrumento, participaciones (hasta 6 decimales) o porcentaje de la posición y fecha de ejecución opcional (yyyy-MM-dd)
public record SellRequest(@NotNull @Positive Long instrumentId,
                          @DecimalMin("0.000001") @Digits(integer = 12, fraction = 6) BigDecimal shares,
                          @DecimalMin("0.01") @DecimalMax("100") @Digits(integer = 3, fraction = 2) BigDecimal percent,
                          LocalDate tradeDate) {

    // Se indica una sola cantidad: participaciones o porcentaje
    @AssertTrue
    public boolean isSingleQuantity() {
        return (shares == null) != (percent == null);
    }
}
