package com.noemmang.yoofinans.tax.adapter.in;

import com.noemmang.yoofinans.tax.domain.TaxReport;
import java.math.BigDecimal;
import java.util.List;

// Respuesta de la API: los ejercicios van del más reciente al más antiguo
public record TaxReportResponse(String currency, BigDecimal pendingDeferredLoss, List<TaxReport.Year> years) {

    // Recibe la estimación de dominio (records sin datos internos) y la devuelve ordenada para mostrar
    static TaxReportResponse from(TaxReport report) {
        return new TaxReportResponse(report.currency(), report.pendingDeferredLoss(), report.years().reversed());
    }
}
