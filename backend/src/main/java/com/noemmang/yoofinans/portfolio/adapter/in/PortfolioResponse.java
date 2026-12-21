package com.noemmang.yoofinans.portfolio.adapter.in;

import com.noemmang.yoofinans.portfolio.domain.FeeSchedule;
import com.noemmang.yoofinans.portfolio.domain.Portfolio;
import java.math.BigDecimal;
import java.time.Instant;

// Datos de una cartera para la API, con sus comisiones
public record PortfolioResponse(Long id, String name, String currency, BigDecimal initialCash,
                                BigDecimal cashBalance, FeesResponse fees, Instant createdAt) {

    // Comisiones de compra y de venta: fijo en euros y porcentaje (por ejemplo 0.25 es el 0,25 %)
    public record FeesResponse(BigDecimal buyFixed, BigDecimal buyPercent, BigDecimal sellFixed, BigDecimal sellPercent) {

        static FeesResponse from(FeeSchedule fees) {
            return new FeesResponse(fees.buyFixed(), fees.buyPercent(), fees.sellFixed(), fees.sellPercent());
        }
    }

    // Convierte una cartera de dominio en su respuesta
    static PortfolioResponse from(Portfolio portfolio) {
        return new PortfolioResponse(portfolio.id(), portfolio.name(), portfolio.currency(), portfolio.initialCash(),
                portfolio.cashBalance(), FeesResponse.from(portfolio.fees()), portfolio.createdAt());
    }
}
