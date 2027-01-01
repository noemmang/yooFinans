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
import com.noemmang.yoofinans.portfolio.domain.FeeSchedule;
import com.noemmang.yoofinans.portfolio.domain.Portfolio;
import com.noemmang.yoofinans.trading.domain.AmountTooSmallException;
import com.noemmang.yoofinans.trading.domain.CommissionExceedsProceedsException;
import com.noemmang.yoofinans.trading.domain.CurrencyMismatchException;
import com.noemmang.yoofinans.trading.domain.FundOrder;
import com.noemmang.yoofinans.trading.domain.Transfer;
import com.noemmang.yoofinans.trading.domain.Holding;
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
import java.time.LocalDate;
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

    // Da una orden de traspaso por participaciones o por porcentaje de lo disponible (una de las dos es null)
    public FundOrderView placeTransfer(Long userId, Long portfolioId, Long fromInstrumentId, Long toInstrumentId,
                                       BigDecimal shares, BigDecimal percent) {
        Portfolio portfolio = portfolioService.getForUpdate(userId, portfolioId);
        tradingService.ensureTransferable(fromInstrumentId, toInstrumentId);
        Instrument from = fund(portfolio, fromInstrumentId);
        Instrument to = fund(portfolio, toInstrumentId);
        Holding available = tradingService.available(portfolioId, fromInstrumentId);
        BigDecimal quantity = percent == null ? shares : available.portion(percent);
        if (quantity.signum() == 0) {
            throw new AmountTooSmallException();
        }
        if (quantity.compareTo(available.shares()) > 0) {
            throw new InsufficientSharesException();
        }
        // Con dos horas límite distintas vale la más temprana
        LocalTime limit = cutoff(from).isBefore(cutoff(to)) ? cutoff(from) : cutoff(to);
        return view(orderRepository.save(FundOrder.transfer(portfolioId, fromInstrumentId, toInstrumentId, quantity,
                Instant.now(), limit)), limit);
    }

    // Órdenes pendientes y rechazadas de una cartera del usuario
    @Transactional(readOnly = true)
    public List<FundOrderView> list(Long userId, Long portfolioId) {
        portfolioService.getFor(userId, portfolioId);
        return orderRepository.findOpenByPortfolioId(portfolioId).stream()
                .map(order -> view(order, cutoff(order)))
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
                && !order.cancellableAt(Instant.now(), cutoff(order))) {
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
        if (order.type() == TransactionType.TRANSFER_OUT) {
            executeTransfer(portfolio, order);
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
            transaction = calculate(order, price, portfolio.fees());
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

    // Ejecuta un traspaso con la primera sesión desde la fecha de valoración en la que los dos fondos tienen valor
    private void executeTransfer(Portfolio portfolio, FundOrder order) {
        var limit = order.valuationDate().plusDays(FundOrder.MAX_WAIT_DAYS - 1);
        List<MarketPrice> from = marketPriceRepository.findByInstrumentIdBetween(order.instrumentId(),
                order.valuationDate(), limit);
        List<MarketPrice> to = marketPriceRepository.findByInstrumentIdBetween(order.targetInstrumentId(),
                order.valuationDate(), limit);
        for (MarketPrice out : from) {
            MarketPrice in = to.stream().filter(price -> price.priceDate().equals(out.priceDate()))
                    .findFirst().orElse(null);
            if (in == null) {
                continue;
            }
            if (out.validationStatus() == ValidationStatus.SUSPECT
                    || in.validationStatus() == ValidationStatus.SUSPECT) {
                reject(portfolio, order, RejectionReason.PRICE_NOT_RELIABLE);
                return;
            }
            settleTransfer(portfolio, order, out, in);
            return;
        }
        // Sin sesión común: se rechaza cuando ya no puede llegar ninguna
        boolean fromPassed = passed(order.instrumentId(), limit);
        boolean toPassed = passed(order.targetInstrumentId(), limit);
        if ((fromPassed && toPassed) || (from.isEmpty() && fromPassed) || (to.isEmpty() && toPassed)) {
            reject(portfolio, order, RejectionReason.NO_PRICE_AVAILABLE);
        }
    }

    private void settleTransfer(Portfolio portfolio, FundOrder order, MarketPrice out, MarketPrice in) {
        if (tradingService.heldShares(order.portfolioId(), order.instrumentId()).compareTo(order.shares()) < 0) {
            reject(portfolio, order, RejectionReason.INSUFFICIENT_SHARES);
            return;
        }
        Transfer transfer;
        try {
            transfer = Transfer.of(order.portfolioId(), order.instrumentId(), order.targetInstrumentId(),
                    out.priceDate(), out.closePrice(), out.source(), in.closePrice(), in.source(), out.currency(),
                    order.shares());
        } catch (AmountTooSmallException e) {
            reject(portfolio, order, RejectionReason.AMOUNT_TOO_SMALL);
            return;
        }
        Transfer saved = tradingService.recordTransfer(transfer);
        orderRepository.save(order.executed(saved.out().id(), Instant.now()));
        notificationService.publish(Notification.orderTransferred(portfolio.userId(), portfolio.id(),
                instrument(order.targetInstrumentId()).getTicker(), out.priceDate(), saved.in().grossAmount()));
    }

    // Indica si el fondo ya tiene valores posteriores a esa fecha
    private boolean passed(Long instrumentId, LocalDate date) {
        return marketPriceRepository.findLatestByInstrumentId(instrumentId)
                .map(latest -> latest.priceDate().isAfter(date))
                .orElse(false);
    }

    // Hora límite de una orden guardada: la del fondo o, en un traspaso, la más temprana de los dos
    private LocalTime cutoff(FundOrder order) {
        LocalTime own = cutoff(instrument(order.instrumentId()));
        if (order.targetInstrumentId() == null) {
            return own;
        }
        LocalTime target = cutoff(instrument(order.targetInstrumentId()));
        return own.isBefore(target) ? own : target;
    }

    // Usa las comisiones actuales de la cartera, no las que había al enviar la orden
    private Transaction calculate(FundOrder order, MarketPrice price, FeeSchedule fees) {
        if (order.type() == TransactionType.BUY) {
            return Transaction.buy(order.portfolioId(), order.instrumentId(), price.priceDate(), price.closePrice(),
                    price.source(), price.currency(), order.amount(), fees);
        }
        if (tradingService.heldShares(order.portfolioId(), order.instrumentId()).compareTo(order.shares()) < 0) {
            throw new InsufficientSharesException();
        }
        return Transaction.sell(order.portfolioId(), order.instrumentId(), price.priceDate(), price.closePrice(),
                price.source(), price.currency(), order.shares(), fees);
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
