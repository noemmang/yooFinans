package com.noemmang.yoofinans.portfolio.application;

import com.noemmang.yoofinans.portfolio.domain.FeeSchedule;
import com.noemmang.yoofinans.portfolio.domain.Portfolio;
import com.noemmang.yoofinans.portfolio.domain.PortfolioLimitReachedException;
import com.noemmang.yoofinans.portfolio.domain.PortfolioNameAlreadyUsedException;
import com.noemmang.yoofinans.portfolio.domain.PortfolioNotFoundException;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Casos de uso de carteras; siempre trabajan sobre las carteras del usuario indicado, nunca de otros
@Service
@Transactional
public class PortfolioService {

    public static final int MAX_PORTFOLIOS_PER_USER = 10;

    private final PortfolioRepository portfolioRepository;

    public PortfolioService(PortfolioRepository portfolioRepository) {
        this.portfolioRepository = portfolioRepository;
    }

    // Crea una cartera con el importe de partida indicado; lanza si se supera el límite o el nombre ya está en uso
    public Portfolio create(Long userId, String name, BigDecimal initialCash) {
        Portfolio portfolio = Portfolio.open(userId, name, initialCash);
        if (portfolioRepository.countByUserId(userId) >= MAX_PORTFOLIOS_PER_USER) {
            throw new PortfolioLimitReachedException();
        }
        if (portfolioRepository.existsByUserIdAndName(userId, portfolio.name())) {
            throw new PortfolioNameAlreadyUsedException();
        }
        return portfolioRepository.save(portfolio);
    }

    // Devuelve las carteras del usuario
    @Transactional(readOnly = true)
    public List<Portfolio> listFor(Long userId) {
        return portfolioRepository.findAllByUserId(userId);
    }

    // Devuelve una cartera del usuario o lanza PortfolioNotFoundException si no existe o es de otro
    @Transactional(readOnly = true)
    public Portfolio getFor(Long userId, Long portfolioId) {
        return portfolioRepository.findByIdAndUserId(portfolioId, userId)
                .orElseThrow(() -> new PortfolioNotFoundException(portfolioId));
    }

    // Devuelve una cartera del usuario con su fila bloqueada hasta el final de la transacción que llama; es lo primero que hace toda compra, venta o cambio de comisiones
    public Portfolio getForUpdate(Long userId, Long portfolioId) {
        return portfolioRepository.findByIdAndUserIdForUpdate(portfolioId, userId)
                .orElseThrow(() -> new PortfolioNotFoundException(portfolioId));
    }

    // Bloquea una cartera sin usuario que la pida; solo para el Job de planes, nunca para una petición web
    public Portfolio lockById(Long portfolioId) {
        return portfolioRepository.findByIdForUpdate(portfolioId)
                .orElseThrow(() -> new PortfolioNotFoundException(portfolioId));
    }

    // Cambia las comisiones de una cartera del usuario; solo afectan a las operaciones futuras
    public Portfolio updateFees(Long userId, Long portfolioId, FeeSchedule fees) {
        Portfolio portfolio = getForUpdate(userId, portfolioId);
        portfolioRepository.updateFees(portfolioId, fees);
        return portfolio.withFees(fees);
    }
}
