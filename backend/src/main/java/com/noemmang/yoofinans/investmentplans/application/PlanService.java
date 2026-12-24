package com.noemmang.yoofinans.investmentplans.application;

import com.noemmang.yoofinans.instruments.application.InstrumentRepository;
import com.noemmang.yoofinans.instruments.domain.InstrumentNotFoundException;
import com.noemmang.yoofinans.investmentplans.domain.Frequency;
import com.noemmang.yoofinans.investmentplans.domain.InvestmentPlan;
import com.noemmang.yoofinans.investmentplans.domain.PlanNotFoundException;
import com.noemmang.yoofinans.investmentplans.domain.StartDateWithoutPricesException;
import com.noemmang.yoofinans.marketdata.application.MarketPriceRepository;
import com.noemmang.yoofinans.marketdata.domain.MarketPrice;
import com.noemmang.yoofinans.portfolio.application.PortfolioService;
import com.noemmang.yoofinans.portfolio.domain.Portfolio;
import com.noemmang.yoofinans.trading.application.TradingService;
import com.noemmang.yoofinans.trading.domain.CurrencyMismatchException;
import com.noemmang.yoofinans.trading.domain.NoPriceAvailableException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Casos de uso de los planes periódicos; todo cambio bloquea antes la fila de la cartera
@Service
@Transactional
public class PlanService {

    private static final LocalDate FIRST_DATE = LocalDate.of(1900, 1, 1);
    private static final LocalDate LAST_DATE = LocalDate.of(9999, 12, 31);

    private final PlanRepository planRepository;
    private final PortfolioService portfolioService;
    private final TradingService tradingService;
    private final InstrumentRepository instrumentRepository;
    private final MarketPriceRepository marketPriceRepository;

    public PlanService(PlanRepository planRepository, PortfolioService portfolioService, TradingService tradingService,
                       InstrumentRepository instrumentRepository, MarketPriceRepository marketPriceRepository) {
        this.planRepository = planRepository;
        this.portfolioService = portfolioService;
        this.tradingService = tradingService;
        this.instrumentRepository = instrumentRepository;
        this.marketPriceRepository = marketPriceRepository;
    }

    // Crea el plan y hace en el momento las compras que ya tengan precio (si empieza en el pasado)
    // Lanza PortfolioNotFound, InstrumentNotFound, NoPriceAvailable, CurrencyMismatch o StartDateWithoutPrices
    public InvestmentPlan create(Long userId, Long portfolioId, Long instrumentId, BigDecimal amount,
                                 Frequency frequency, int every, LocalDate startDate) {
        Portfolio portfolio = portfolioService.getForUpdate(userId, portfolioId);
        instrumentRepository.findById(instrumentId)
                .orElseThrow(() -> new InstrumentNotFoundException(instrumentId));
        MarketPrice latest = marketPriceRepository.findLatestByInstrumentId(instrumentId)
                .orElseThrow(NoPriceAvailableException::new);
        if (!latest.currency().equals(portfolio.currency())) {
            throw new CurrencyMismatchException();
        }
        if (marketPriceRepository.findByInstrumentIdBetween(instrumentId, FIRST_DATE, startDate).isEmpty()) {
            throw new StartDateWithoutPricesException();
        }
        InvestmentPlan plan = planRepository.save(
                new InvestmentPlan(null, portfolioId, instrumentId, amount, frequency, every, startDate, 0));
        return execute(portfolio, plan);
    }

    // Planes de una cartera del usuario
    @Transactional(readOnly = true)
    public List<InvestmentPlan> list(Long userId, Long portfolioId) {
        portfolioService.getFor(userId, portfolioId);
        return planRepository.findAllByPortfolioId(portfolioId);
    }

    // Borra el plan; las compras que ya hizo se conservan
    public void delete(Long userId, Long portfolioId, Long planId) {
        portfolioService.getForUpdate(userId, portfolioId);
        planRepository.findById(planId)
                .filter(plan -> plan.portfolioId().equals(portfolioId))
                .orElseThrow(PlanNotFoundException::new);
        planRepository.delete(planId);
    }

    // Todos los planes, para que el Job los recorra
    @Transactional(readOnly = true)
    public List<InvestmentPlan> findAll() {
        return planRepository.findAll();
    }

    // Ejecuta lo pendiente de un plan en su propia transacción; si ya no existe no hace nada
    // El plan se lee después de bloquear la cartera: dos ejecuciones a la vez no compran dos veces
    public void run(Long portfolioId, Long planId) {
        Portfolio portfolio = portfolioService.lockById(portfolioId);
        planRepository.findById(planId).ifPresent(plan -> execute(portfolio, plan));
    }

    private InvestmentPlan execute(Portfolio portfolio, InvestmentPlan plan) {
        InvestmentPlan.Due due = plan.due(marketPriceRepository.findByInstrumentIdBetween(
                plan.instrumentId(), plan.nextDate(), LAST_DATE));
        due.sessions().forEach(price ->
                tradingService.recordBuy(portfolio, plan.instrumentId(), price, plan.amount()));
        return due.plan().equals(plan) ? plan : planRepository.save(due.plan());
    }
}
