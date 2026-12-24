package com.noemmang.yoofinans.investmentplans.adapter.in;

import com.noemmang.yoofinans.investmentplans.domain.Frequency;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.LocalDate;

// Cuerpo de POST .../plans: instrumento, importe (1 a 10.000.000), cada cuántas semanas o meses y fecha de la primera compra
public record CreatePlanRequest(@NotNull @Positive Long instrumentId,
                                @NotNull @DecimalMin("1") @DecimalMax("10000000") @Digits(integer = 8, fraction = 2) BigDecimal amount,
                                @NotNull Frequency frequency,
                                @NotNull @Min(1) @Max(52) Integer every,
                                @NotNull LocalDate startDate) {
}
