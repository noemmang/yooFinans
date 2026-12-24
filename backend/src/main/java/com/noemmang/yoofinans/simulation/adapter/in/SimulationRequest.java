package com.noemmang.yoofinans.simulation.adapter.in;

import com.noemmang.yoofinans.simulation.domain.ContributionFrequency;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

// Cuerpo de la simulación; "to" es opcional (hoy)
public record SimulationRequest(
        @NotNull @DecimalMin("1") @DecimalMax("1000000") @Digits(integer = 7, fraction = 2) BigDecimal amount,
        @NotNull ContributionFrequency frequency,
        @NotNull LocalDate from,
        LocalDate to,
        @NotNull @DecimalMin("0") @DecimalMax("1000") @Digits(integer = 4, fraction = 2) BigDecimal feeFixed,
        @NotNull @DecimalMin("0") @DecimalMax("10") @Digits(integer = 2, fraction = 4) BigDecimal feePercent,
        @NotEmpty @Size(max = 10) List<@NotNull @Valid Allocation> allocations) {

    public record Allocation(@NotNull Long instrumentId,
                             @NotNull @DecimalMin("1") @DecimalMax("100") @Digits(integer = 3, fraction = 2) BigDecimal percent) {
    }
}
