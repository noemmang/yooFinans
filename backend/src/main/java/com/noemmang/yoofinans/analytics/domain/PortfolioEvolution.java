package com.noemmang.yoofinans.analytics.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

// Serie del patrimonio; skippedDates son las sesiones sin precio de algún instrumento en cartera, que no se rellenan
public record PortfolioEvolution(String currency, BigDecimal initialCash, List<EvolutionPoint> points,
                                 List<LocalDate> skippedDates) {
}
