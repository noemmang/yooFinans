package com.noemmang.yoofinans.trading.application;

import com.noemmang.yoofinans.instruments.application.InstrumentRepository;
import com.noemmang.yoofinans.instruments.domain.Instrument;
import com.noemmang.yoofinans.instruments.domain.InstrumentNotFoundException;
import com.noemmang.yoofinans.instruments.domain.InstrumentType;
import com.noemmang.yoofinans.marketdata.application.MarketPriceRepository;
import com.noemmang.yoofinans.marketdata.domain.MarketPrice;
import com.noemmang.yoofinans.marketdata.domain.ValidationStatus;
import com.noemmang.yoofinans.notifications.application.NotificationService;
import com.noemmang.yoofinans.notifications.domain.Notification;
import com.noemmang.yoofinans.portfolio.application.PortfolioService;
import com.noemmang.yoofinans.portfolio.domain.Portfolio;
import com.noemmang.yoofinans.trading.domain.AmountTooSmallException;
import com.noemmang.yoofinans.trading.domain.CommissionExceedsProceedsException;
import com.noemmang.yoofinans.trading.domain.CurrencyMismatchException;
import com.noemmang.yoofinans.trading.domain.FundOrder;
import com.noemmang.yoofinans.trading.domain.FundOrderNotFoundException;
import com.noemmang.yoofinans.trading.domain.FundOrderStatus;
import com.noemmang.yoofinans.trading.domain.InstrumentNotAFundException;
import com.noemmang.yoofinans.trading.domain.InsufficientSharesException;
import com.noemmang.yoofinans.trading.domain.OrderNotCancellableException;
import com.noemmang.yoofinans.trading.domain.RejectionReason;
import com.noemmang.yoofinans.trading.domain.Transaction;
import com.noemmang.yoofinans.trading.domain.TransactionType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Casos de uso de las órdenes de fondos; todo cambio bloquea antes la fila de la cartera
@Service
@Transactional
public class FundOrderService {

    private final FundOrderRepository orderRepository;
    private final TradingService tradingService;
    private final PortfolioService portfolioService;
    private final InstrumentRepository instrumentRepository;
    private final MarketPriceRepository marketPriceRepository;
    private final NotificationService notificationService;

    public FundOrderService(FundOrderRepository orderRepository, TradingService tradingService,
                            PortfolioService portfolioService, InstrumentRepository instrumentRepository,
                            MarketPriceRepository marketPriceRepository, NotificationService notificationService) {
        this.orderRepository = orderRepository;
        this.tradingService = tradingService;
        this.portfolioService = portfolioService;
        this.instrumentRepository = instrumentRepository;
        this.marketPriceRepository = marketPriceRepository;
        this.notificationService = notificationService;
    }

    // Da una orden de compra por importe; no mueve dinero ni participaciones hasta que se ejecuta
    public FundOrderView placeBuy(Long userId, Long portfolioId, Long instrumentId, BigDecimal amount) {
        Portfolio portfolio = portfolioService.getForUpdate(userId, portfolioId);
        Instrument fund = fund(portfolio, instrumentId);
        return view(orderRepository.save(FundOrder.buy(portfolioId, instrumentId, amount, portfolio.fees(),
                Instant.now(), cutoff(fund))), cutoff(fund));
    }

    // Da una orden de venta por participaciones o por porcentaje de lo disponible (una de las dos es null)
    public FundOrderView placeSell(Long userId, Long portfolioId, Long instrumentId, BigDecimal shares,
                                   BigDecimal percent) {
        Portfolio portfolio = portfolioService.getForUpdate(userId, portfolioId);
        Instrument fund = fund(portfolio, instrumentId);
        BigDecimal quantity = percent == null ? shares
                : tradingService.available(portfolioId, instrumentId).portion(percent);
        if (quantity.signum() == 0) {
            throw new AmountTooSmallException();
        }
        if (quantity.compareTo(tradingService.available(portfolioId, instrumentId).shares()) > 0) {
            throw new InsufficientSharesException();
        }
        return view(orderRepository.save(FundOrder.sell(portfolioId, instrumentId, quantity, portfolio.fees(),
                Instant.now(), cutoff(fund))), cutoff(fund));
    }

    // Órdenes pendientes y rechazadas de una cartera del usuario
    @Transactional(readOnly = true)
    public List<FundOrderView> list(Long userId, Long portfolioId) {
        portfolioService.getFor(userId, portfolioId);
        return orderRepository.findOpenByPortfolioId(portfolioId).stream()
                .map(order -> view(order, cutoff(instrument(order.instrumentId()))))
                .toList();
    }

    // Anula una orden pendiente (antes de su hora límite) o descarta una rechazada
    public void remove(Long userId, Long portfolioId, Long orderId) {
        portfolioService.getForUpdate(userId, portfolioId);
        FundOrder order = orderRepository.findById(orderId)
                .filter(found -> found.portfolioId().equals(portfolioId))
                .filter(found -> found.status() != FundOrderStatus.EXECUTED)
                .orElseThrow(FundOrderNotFoundException::new);
        if (order.status() == FundOrderStatus.PENDING
                && !order.cancellableAt(Instant.now(), cutoff(instrument(order.instrumentId())))) {
            throw new OrderNotCancellableException();
        }
        orderRepository.delete(orderId);
    }

    // Todas las pendientes, para que el Job las recorra
    @Transactional(readOnly = true)
    public List<FundOrder> findPending() {
        return orderRepository.findAllPending();
    }

    // Ejecuta una orden si ya hay valor liquidativo; si no, sigue pendiente. Usa el primero desde la fecha de valoración
    // La cartera se bloquea antes de leer la orden: dos ejecuciones a la vez no la repiten
    public void execute(Long portfolioId, Long orderId) {
        Portfolio portfolio = portfolioService.lockById(portfolioId);
        FundOrder order = orderRepository.findById(orderId)
                .filter(found -> found.status() == FundOrderStatus.PENDING)
                .orElse(null);
        if (order == null) {
            return;
        }
        var limit = order.valuationDate().plusDays(FundOrder.MAX_WAIT_DAYS - 1);
        List<MarketPrice> prices = marketPriceRepository.findByInstrumentIdBetween(order.instrumentId(),
                order.valuationDate(), limit);
        if (prices.isEmpty()) {
            // Si ya hay precios posteriores al plazo, ese hueco no se va a rellenar
            boolean missed = marketPriceRepository.findLatestByInstrumentId(order.instrumentId())
                    .map(latest -> latest.priceDate().isAfter(limit))
                    .orElse(false);
            if (missed) {
                reject(portfolio, order, RejectionReason.NO_PRICE_AVAILABLE);
            }
            return;
        }
        MarketPrice price = prices.getFirst();
        if (price.validationStatus() == ValidationStatus.SUSPECT) {
            reject(portfolio, order, RejectionReason.PRICE_NOT_RELIABLE);
            return;
        }
        // El cálculo se hace aquí, con el dominio: un rechazo no debe deshacer la transacción
        Transaction transaction;
        try {
            transaction = calculate(order, price);
        } catch (AmountTooSmallException e) {
            reject(portfolio, order, RejectionReason.AMOUNT_TOO_SMALL);
            return;
        } catch (CommissionExceedsProceedsException e) {
            reject(portfolio, order, RejectionReason.COMMISSION_EXCEEDS_PROCEEDS);
            return;
        } catch (InsufficientSharesException e) {
            reject(portfolio, order, RejectionReason.INSUFFICIENT_SHARES);
            return;
        }
        Transaction saved = tradingService.record(transaction);
        orderRepository.save(order.executed(saved.id(), Instant.now()));
        notificationService.publish(Notification.orderExecuted(portfolio.userId(), portfolio.id(),
                order.type() == TransactionType.BUY, instrument(order.instrumentId()).getTicker(),
                saved.executionDate(), saved.price(), saved.grossAmount()));
    }

    private Transaction calculate(FundOrder order, MarketPrice price) {
        if (order.type() == TransactionType.BUY) {
            return Transaction.buy(order.portfolioId(), order.instrumentId(), price.priceDate(), price.closePrice(),
                    price.source(), price.currency(), order.amount(), order.fees());
        }
        if (tradingService.heldShares(order.portfolioId(), order.instrumentId()).compareTo(order.shares()) < 0) {
            throw new InsufficientSharesException();
        }
        return Transaction.sell(order.portfolioId(), order.instrumentId(), price.priceDate(), price.closePrice(),
                price.source(), price.currency(), order.shares(), order.fees());
    }

    private void reject(Portfolio portfolio, FundOrder order, RejectionReason reason) {
        orderRepository.save(order.rejected(reason, Instant.now()));
        notificationService.publish(Notification.orderRejected(portfolio.userId(), portfolio.id(),
                instrument(order.instrumentId()).getTicker(), order.valuationDate()));
    }

    private Instrument instrument(Long instrumentId) {
        return instrumentRepository.findById(instrumentId)
                .orElseThrow(() -> new InstrumentNotFoundException(instrumentId));
    }

    private Instrument fund(Portfolio portfolio, Long instrumentId) {
        Instrument instrument = instrument(instrumentId);
        if (instrument.getInstrumentType() != InstrumentType.FUND) {
            throw new InstrumentNotAFundException();
        }
        if (!instrument.getCurrency().equals(portfolio.currency())) {
            throw new CurrencyMismatchException();
        }
        return instrument;
    }

    private static LocalTime cutoff(Instrument instrument) {
        return instrument.getOrderCutoff() == null ? FundOrder.DEFAULT_CUTOFF : instrument.getOrderCutoff();
    }

    private static FundOrderView view(FundOrder order, LocalTime cutoff) {
        return new FundOrderView(order, order.cancellableAt(Instant.now(), cutoff));
    }
}
