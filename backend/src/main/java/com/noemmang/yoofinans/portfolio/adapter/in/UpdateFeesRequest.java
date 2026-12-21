package com.noemmang.yoofinans.portfolio.adapter.in;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

// Cuerpo de PUT /api/portfolios/{id}/fees: fijo en euros (0 a 1.000, 2 decimales) y porcentaje (0 a 10, 4 decimales) de compra y de venta; sustituye a los anteriores
public record UpdateFeesRequest(
        @NotNull @DecimalMin("0") @DecimalMax("1000") @Digits(integer = 4, fraction = 2) BigDecimal buyFixed,
        @NotNull @DecimalMin("0") @DecimalMax("10") @Digits(integer = 2, fraction = 4) BigDecimal buyPercent,
        @NotNull @DecimalMin("0") @DecimalMax("1000") @Digits(integer = 4, fraction = 2) BigDecimal sellFixed,
        @NotNull @DecimalMin("0") @DecimalMax("10") @Digits(integer = 2, fraction = 4) BigDecimal sellPercent) {
}
