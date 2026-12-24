package com.noemmang.yoofinans.analytics.adapter.in;

import com.noemmang.yoofinans.analytics.domain.EvolutionPoint;
import com.noemmang.yoofinans.analytics.domain.PortfolioEvolution;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

// Evolución de la cartera para la API
public record PortfolioEvolutionResponse(String currency, List<Point> points, List<LocalDate> skippedDates) {

    // Cartera al cierre de una sesión
    public record Point(LocalDate date, BigDecimal invested, BigDecimal withdrawn, BigDecimal marketValue,
                        BigDecimal gain) {

        static Point from(EvolutionPoint p) {
            return new Point(p.date(), p.invested(), p.withdrawn(), p.marketValue(), p.gain());
        }
    }

    // Convierte la serie de dominio en su respuesta
    static PortfolioEvolutionResponse from(PortfolioEvolution e) {
        return new PortfolioEvolutionResponse(e.currency(),
                e.points().stream().map(Point::from).toList(), e.skippedDates());
    }
}
