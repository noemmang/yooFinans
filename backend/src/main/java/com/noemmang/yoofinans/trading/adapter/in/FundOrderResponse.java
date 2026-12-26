package com.noemmang.yoofinans.trading.adapter.in;

import com.noemmang.yoofinans.trading.application.FundOrderView;
import com.noemmang.yoofinans.trading.domain.FundOrder;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

// Orden de fondo para la API
public record FundOrderResponse(Long id, Long instrumentId, String type, BigDecimal amount, BigDecimal shares,
                                Instant requestedAt, LocalDate valuationDate, String status, String rejectionReason,
                                boolean cancellable, Long targetInstrumentId) {

    static FundOrderResponse from(FundOrderView view) {
        FundOrder order = view.order();
        return new FundOrderResponse(order.id(), order.instrumentId(), order.type().name(), order.amount(),
                order.shares(), order.requestedAt(), order.valuationDate(), order.status().name(),
                order.rejectionReason() == null ? null : order.rejectionReason().name(), view.cancellable(), order.targetInstrumentId());
    }
}
