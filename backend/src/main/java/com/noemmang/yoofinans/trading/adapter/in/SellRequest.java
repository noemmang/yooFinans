package com.noemmang.yoofinans.trading.adapter.in;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.LocalDate;

// Cuerpo de POST .../transactions/sell: instrumento, participaciones a vender (hasta 6 decimales) y fecha de ejecución opcional (yyyy-MM-dd)
public record SellRequest(@NotNull @Positive Long instrumentId,
                          @NotNull @DecimalMin("0.000001") @Digits(integer = 12, fraction = 6) BigDecimal shares,
                          LocalDate tradeDate) {
}
