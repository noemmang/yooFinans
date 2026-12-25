package com.noemmang.yoofinans.simulation.adapter.in;

import com.noemmang.yoofinans.simulation.domain.ContributionFrequency;
import com.noemmang.yoofinans.simulation.domain.SavedSimulation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

// Cuerpo para guardar una simulación, con los mismos límites que al calcularla
public record SaveSimulationRequest(
        @NotBlank @Size(max = 50) String name,
        @NotNull @DecimalMin("1") @DecimalMax("1000000") @Digits(integer = 7, fraction = 2) BigDecimal amount,
        @NotNull ContributionFrequency frequency,
        @NotNull LocalDate from,
        LocalDate to,
        @NotNull @DecimalMin("0") @DecimalMax("1000") @Digits(integer = 4, fraction = 2) BigDecimal feeFixed,
        @NotNull @DecimalMin("0") @DecimalMax("10") @Digits(integer = 2, fraction = 4) BigDecimal feePercent,
        @NotEmpty @Size(max = 20) List<@NotNull @Valid Weight> weights) {

    public record Weight(@NotNull Long instrumentId,
                         @DecimalMin("1") @DecimalMax("100") @Digits(integer = 3, fraction = 2) BigDecimal a,
                         @DecimalMin("1") @DecimalMax("100") @Digits(integer = 3, fraction = 2) BigDecimal b) {
    }

    // Pasa a dominio sin los instrumentos que no entran en ningún reparto
    SavedSimulation toDomain(Long userId) {
        return new SavedSimulation(null, userId, name, amount, frequency, from, to, feeFixed, feePercent,
                weights.stream().filter(w -> w.a() != null || w.b() != null)
                        .map(w -> new SavedSimulation.Weight(w.instrumentId(), w.a(), w.b())).toList());
    }
}
