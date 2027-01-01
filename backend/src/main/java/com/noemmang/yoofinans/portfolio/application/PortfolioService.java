package com.noemmang.yoofinans.portfolio.application;

import com.noemmang.yoofinans.portfolio.domain.FeeSchedule;
import com.noemmang.yoofinans.portfolio.domain.Portfolio;
import com.noemmang.yoofinans.portfolio.domain.PortfolioLimitReachedException;
import com.noemmang.yoofinans.portfolio.domain.PortfolioNameAlreadyUsedException;
import com.noemmang.yoofinans.portfolio.domain.PortfolioNotFoundException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Casos de uso de carteras; siempre trabajan sobre las carteras del usuario indicado, nunca de otros
@Service
@Transactional
public class PortfolioService {

    public static final int MAX_PORTFOLIOS_PER_USER = 10;

    private final PortfolioRepository portfolioRepository;

    private final PastTradeFees pastTradeFees;

    public PortfolioService(PortfolioRepository portfolioRepository, PastTradeFees pastTradeFees) {
        this.portfolioRepository = portfolioRepository;
        this.pastTradeFees = pastTradeFees;
    }

    // Crea una cartera; lanza si se supera el límite o el nombre ya está en uso
    public Portfolio create(Long userId, String name) {
        Portfolio portfolio = Portfolio.open(userId, name);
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

    // Borra una cartera del usuario con todo lo suyo; bloquea antes la fila para no cruzarse con una operación en curso
    public void delete(Long userId, Long portfolioId) {
        getForUpdate(userId, portfolioId);
        portfolioRepository.delete(portfolioId);
    }

    // Cambia el nombre de una cartera del usuario; cambiar solo mayúsculas está permitido, repetir el de otra no
    public Portfolio rename(Long userId, Long portfolioId, String name) {
        Portfolio portfolio = getForUpdate(userId, portfolioId);
        Portfolio renamed = portfolio.renamed(name);
        if (!renamed.name().equalsIgnoreCase(portfolio.name())
                && portfolioRepository.existsByUserIdAndName(userId, renamed.name())) {
            throw new PortfolioNameAlreadyUsedException();
        }
        portfolioRepository.rename(portfolioId, renamed.name());
        return renamed;
    }

    // Cambia las comisiones de una cartera del usuario; valen para todo el historial y para las operaciones futuras
    public Portfolio updateFees(Long userId, Long portfolioId, FeeSchedule fees) {
        Portfolio portfolio = getForUpdate(userId, portfolioId);
        portfolioRepository.updateFees(portfolioId, fees);
        pastTradeFees.recalculate(portfolioId, fees);
        return portfolio.withFees(fees);
    }
}
