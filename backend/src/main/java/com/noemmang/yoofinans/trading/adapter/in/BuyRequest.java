package com.noemmang.yoofinans.trading.adapter.in;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.LocalDate;

// Cuerpo de POST .../transactions/buy: instrumento, importe a invertir en euros (0,01 a 10.000.000 con 2 decimales) y fecha de ejecución opcional (yyyy-MM-dd)
public record BuyRequest(@NotNull @Positive Long instrumentId,
                         @NotNull @DecimalMin("0.01") @DecimalMax("10000000") @Digits(integer = 8, fraction = 2) BigDecimal amount,
                         LocalDate tradeDate) {
}
