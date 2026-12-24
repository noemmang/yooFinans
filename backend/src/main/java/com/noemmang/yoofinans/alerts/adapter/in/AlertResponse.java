package com.noemmang.yoofinans.alerts.adapter.in;

import com.noemmang.yoofinans.alerts.domain.AlertDirection;
import com.noemmang.yoofinans.alerts.domain.PriceAlert;
import java.math.BigDecimal;
import java.time.LocalDate;

// Alerta para la API; triggeredDate y triggeredPrice van a null mientras siga pendiente
public record AlertResponse(Long id, Long instrumentId, AlertDirection direction, BigDecimal targetPrice,
                            LocalDate triggeredDate, BigDecimal triggeredPrice, boolean seen) {

    static AlertResponse from(PriceAlert alert) {
        return new AlertResponse(alert.id(), alert.instrumentId(), alert.direction(), alert.targetPrice(),
                alert.triggeredDate(), alert.triggeredPrice(), alert.seen());
    }
}
