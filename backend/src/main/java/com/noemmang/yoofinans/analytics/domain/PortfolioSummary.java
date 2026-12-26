package com.noemmang.yoofinans.analytics.domain;

import java.math.BigDecimal;
import java.util.List;

// Resumen de una cartera; invested es todo lo pagado en compras y withdrawn lo cobrado en ventas, comisiones incluidas
// Siempre se cumple totalGain = marketValue + withdrawn - invested = realizedGain + unrealizedGain
public record PortfolioSummary(String currency, BigDecimal invested, BigDecimal withdrawn, BigDecimal marketValue,
                               BigDecimal costBasis, BigDecimal unrealizedGain, BigDecimal realizedGain,
                               BigDecimal totalGain, BigDecimal returnPercent, BigDecimal feesPaid,
                               List<PositionSummary> positions, BigDecimal gainSharePercent) {
}
