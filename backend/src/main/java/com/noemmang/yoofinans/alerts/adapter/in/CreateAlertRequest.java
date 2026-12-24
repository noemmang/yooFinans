package com.noemmang.yoofinans.alerts.adapter.in;

import com.noemmang.yoofinans.alerts.domain.AlertDirection;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

// Cuerpo de POST /api/alerts: instrumento, sentido y precio objetivo (0,01 a 1.000.000)
public record CreateAlertRequest(@NotNull @Positive Long instrumentId,
                                 @NotNull AlertDirection direction,
                                 @NotNull @DecimalMin("0.01") @DecimalMax("1000000") @Digits(integer = 7, fraction = 6) BigDecimal targetPrice) {
}
