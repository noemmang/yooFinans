package com.noemmang.yoofinans.portfolio.adapter.in;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

// Cuerpo de POST /api/portfolios: nombre e importe de partida en euros (0,01 a 10.000.000 con 2 decimales)
public record CreatePortfolioRequest(@NotBlank @Size(max = 50) String name,
                                     @NotNull @DecimalMin("0.01") @DecimalMax("10000000")
                                     @Digits(integer = 8, fraction = 2) BigDecimal initialCash) {
}