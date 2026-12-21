package com.noemmang.yoofinans.analytics.domain;

import java.math.BigDecimal;
import java.util.List;

// Resumen de una cartera; siempre se cumple totalGain = totalValue - initialCash = realizedGain + unrealizedGain
public record PortfolioSummary(String currency, BigDecimal initialCash, BigDecimal cash, BigDecimal marketValue,
                               BigDecimal totalValue, BigDecimal costBasis, BigDecimal unrealizedGain,
                               BigDecimal realizedGain, BigDecimal totalGain, BigDecimal returnPercent,
                               BigDecimal feesPaid, BigDecimal cashWeightPercent, List<PositionSummary> positions) {
}
