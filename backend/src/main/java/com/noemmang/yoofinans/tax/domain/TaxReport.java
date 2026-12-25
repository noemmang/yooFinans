package com.noemmang.yoofinans.tax.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

// Estimación fiscal de una cartera: un resumen por ejercicio y las pérdidas que siguen aplazadas por recompra
public record TaxReport(String currency, BigDecimal pendingDeferredLoss, List<Year> years) {

    // gains y losses son lo computable del año; las pérdidas van en positivo; pendingLosses es lo que pasa a años siguientes
    public record Year(int year, boolean closed, boolean provisionalRules, BigDecimal gains, BigDecimal losses,
                       BigDecimal netResult, BigDecimal appliedPriorLosses, BigDecimal taxableBase,
                       BigDecimal estimatedTax, BigDecimal pendingLosses, List<Sale> sales) {
    }

    // result es el de la venta; computableResult suma las pérdidas recuperadas y resta las aplazadas
    // provisional indica que una recompra todavía puede aplazar la pérdida
    public record Sale(LocalDate date, Long instrumentId, String ticker, String name, BigDecimal shares,
                       BigDecimal proceeds, BigDecimal cost, BigDecimal result, BigDecimal deferredLoss,
                       BigDecimal recoveredLoss, BigDecimal computableResult, boolean provisional) {
    }
}
