package com.noemmang.yoofinans.analytics.adapter.in;

import com.noemmang.yoofinans.analytics.domain.PortfolioSummary;
import com.noemmang.yoofinans.analytics.domain.PositionSummary;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

// Resumen de cartera para la API; los porcentajes van de 0 a 100
public record PortfolioSummaryResponse(String currency, BigDecimal invested, BigDecimal withdrawn, BigDecimal marketValue,
                                       BigDecimal costBasis, BigDecimal unrealizedGain, BigDecimal realizedGain,
                                       BigDecimal totalGain, BigDecimal returnPercent, BigDecimal feesPaid,
                                       List<Position> positions, BigDecimal gainSharePercent) {

    // Una posición valorada al último cierre guardado
    public record Position(Long instrumentId, String ticker, String name, BigDecimal shares, BigDecimal price,
                           LocalDate priceDate, boolean priceSuspect, BigDecimal marketValue, BigDecimal costBasis,
                           BigDecimal unrealizedGain, BigDecimal weightPercent, BigDecimal costWeightPercent,
                           BigDecimal returnPercent) {

        static Position from(PositionSummary p) {
            return new Position(p.instrumentId(), p.ticker(), p.name(), p.shares(), p.price(), p.priceDate(),
                    p.priceSuspect(), p.marketValue(), p.costBasis(), p.unrealizedGain(), p.weightPercent(),
                    p.costWeightPercent(), p.returnPercent());
        }
    }

    // Convierte el resumen de dominio en su respuesta
    static PortfolioSummaryResponse from(PortfolioSummary s) {
        return new PortfolioSummaryResponse(s.currency(), s.invested(), s.withdrawn(), s.marketValue(), s.costBasis(),
                s.unrealizedGain(), s.realizedGain(), s.totalGain(), s.returnPercent(), s.feesPaid(),
                s.positions().stream().map(Position::from).toList(), s.gainSharePercent());
    }
}
