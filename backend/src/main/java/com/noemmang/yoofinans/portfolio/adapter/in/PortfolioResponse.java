package com.noemmang.yoofinans.portfolio.adapter.in;

import com.noemmang.yoofinans.portfolio.domain.Portfolio;
import java.math.BigDecimal;
import java.time.Instant;

// Datos de una cartera para la API
public record PortfolioResponse(Long id, String name, String currency, BigDecimal initialCash,
                                BigDecimal cashBalance, Instant createdAt) {

    // Convierte una cartera de dominio en su respuesta
    static PortfolioResponse from(Portfolio portfolio) {
        return new PortfolioResponse(portfolio.id(), portfolio.name(), portfolio.currency(),
                portfolio.initialCash(), portfolio.cashBalance(), portfolio.createdAt());
    }
}