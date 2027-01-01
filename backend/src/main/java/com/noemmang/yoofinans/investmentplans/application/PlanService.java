package com.noemmang.yoofinans.investmentplans.application;

import com.noemmang.yoofinans.instruments.application.InstrumentRepository;
import com.noemmang.yoofinans.instruments.domain.InstrumentNotFoundException;
import com.noemmang.yoofinans.investmentplans.domain.Frequency;
import com.noemmang.yoofinans.investmentplans.domain.InvestmentPlan;
import com.noemmang.yoofinans.investmentplans.domain.PlanLimitReachedException;
import com.noemmang.yoofinans.investmentplans.domain.PlanNotFoundException;
import com.noemmang.yoofinans.investmentplans.domain.StartDateWithoutPricesException;
import com.noemmang.yoofinans.marketdata.application.MarketPriceRepository;
import com.noemmang.yoofinans.marketdata.domain.MarketPrice;
import com.noemmang.yoofinans.notifications.application.NotificationService;
import com.noemmang.yoofinans.notifications.domain.Notification;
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

    // Cada plan genera compras sin intervención: el límite evita llenar la base con el registro abierto
    public static final int MAX_PLANS_PER_PORTFOLIO = 10;

    private static final LocalDate FIRST_DATE = LocalDate.of(1900, 1, 1);
    private static final LocalDate LAST_DATE = LocalDate.of(9999, 12, 31);

    private final PlanRepository planRepository;
    private final PortfolioService portfolioService;
    private final TradingService tradingService;
    private final InstrumentRepository instrumentRepository;
    private final MarketPriceRepository marketPriceRepository;
    private final NotificationService notificationService;

    public PlanService(PlanRepository planRepository, PortfolioService portfolioService, TradingService tradingService,
                       InstrumentRepository instrumentRepository, MarketPriceRepository marketPriceRepository,
                       NotificationService notificationService) {
        this.planRepository = planRepository;
        this.portfolioService = portfolioService;
        this.tradingService = tradingService;
        this.instrumentRepository = instrumentRepository;
        this.marketPriceRepository = marketPriceRepository;
        this.notificationService = notificationService;
    }

    // Crea el plan y hace en el momento las compras que ya tengan precio (si empieza en el pasado)
    // Lanza PortfolioNotFound, InstrumentNotFound, NoPriceAvailable, CurrencyMismatch, StartDateWithoutPrices o PlanLimitReached
    public InvestmentPlan create(Long userId, Long portfolioId, Long instrumentId, BigDecimal amount,
                                 Frequency frequency, LocalDate startDate) {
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
        if (planRepository.findAllByPortfolioId(portfolioId).size() >= MAX_PLANS_PER_PORTFOLIO) {
            throw new PlanLimitReachedException();
        }
        InvestmentPlan plan = planRepository.save(
                new InvestmentPlan(null, portfolioId, instrumentId, amount, frequency, startDate, 0));
        return buy(portfolio, plan, due(plan));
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

    // Ejecuta lo pendiente de un plan en su propia transacción y avisa de lo comprado; si ya no existe no hace nada
    // El plan se lee después de bloquear la cartera: dos ejecuciones a la vez no compran dos veces
    public void run(Long portfolioId, Long planId) {
        Portfolio portfolio = portfolioService.lockById(portfolioId);
        planRepository.findById(planId).ifPresent(plan -> {
            InvestmentPlan.Due due = due(plan);
            buy(portfolio, plan, due);
            if (!due.sessions().isEmpty()) {
                notifyPurchases(portfolio, plan, due.sessions());
            }
            if (!due.skipped().isEmpty()) {
                notificationService.publish(Notification.planSkipped(portfolio.userId(), portfolio.id(), ticker(plan),
                        due.skipped().size(), plan.amount(), due.skipped().getLast()));
            }
        });
    }

    // Avisa de que un plan no ha podido comprar; va en otra transacción porque la de run ya se ha deshecho
    // El plan no ha avanzado, así que cada periodo atascado avisa una sola vez
    public void notifyFailure(Long portfolioId, Long planId) {
        Portfolio portfolio = portfolioService.lockById(portfolioId);
        planRepository.findById(planId).ifPresent(plan -> notificationService.publishOnce(Notification.planFailed(
                portfolio.userId(), portfolio.id(), ticker(plan), plan.nextDate(), plan.amount())));
    }

    // Periodos del plan que ya tienen sesión para comprar
    private InvestmentPlan.Due due(InvestmentPlan plan) {
        return plan.due(marketPriceRepository.findByInstrumentIdBetween(plan.instrumentId(), plan.nextDate(), LAST_DATE));
    }

    // Hace las compras y guarda el avance del plan
    private InvestmentPlan buy(Portfolio portfolio, InvestmentPlan plan, InvestmentPlan.Due due) {
        due.sessions().forEach(price ->
                tradingService.recordBuy(portfolio, plan.instrumentId(), price, plan.amount()));
        return due.plan().equals(plan) ? plan : planRepository.save(due.plan());
    }

    // Un solo aviso por ejecución, aunque se hayan recuperado varios periodos
    private void notifyPurchases(Portfolio portfolio, InvestmentPlan plan, List<MarketPrice> sessions) {
        notificationService.publish(Notification.planExecuted(portfolio.userId(), portfolio.id(), ticker(plan),
                sessions.size(), plan.amount().multiply(BigDecimal.valueOf(sessions.size())),
                sessions.getLast().priceDate()));
    }

    private String ticker(InvestmentPlan plan) {
        return instrumentRepository.findById(plan.instrumentId()).orElseThrow().getTicker();
    }
}
