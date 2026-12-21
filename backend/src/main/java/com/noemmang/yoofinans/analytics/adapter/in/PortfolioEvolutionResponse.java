package com.noemmang.yoofinans.analytics.adapter.in;

import com.noemmang.yoofinans.analytics.domain.EvolutionPoint;
import com.noemmang.yoofinans.analytics.domain.PortfolioEvolution;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

// Evolución del patrimonio para la API
public record PortfolioEvolutionResponse(String currency, BigDecimal initialCash, List<Point> points,
                                         List<LocalDate> skippedDates) {

    // Patrimonio al cierre de una sesión
    public record Point(LocalDate date, BigDecimal cash, BigDecimal marketValue, BigDecimal totalValue,
                        BigDecimal gain) {

        static Point from(EvolutionPoint p) {
            return new Point(p.date(), p.cash(), p.marketValue(), p.totalValue(), p.gain());
        }
    }

    // Convierte la serie de dominio en su respuesta
    static PortfolioEvolutionResponse from(PortfolioEvolution e) {
        return new PortfolioEvolutionResponse(e.currency(), e.initialCash(),
                e.points().stream().map(Point::from).toList(), e.skippedDates());
    }
}
