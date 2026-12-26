package com.noemmang.yoofinans.trading.application;

import com.noemmang.yoofinans.trading.domain.AmountTooSmallException;
import com.noemmang.yoofinans.instruments.application.InstrumentRepository;
import com.noemmang.yoofinans.instruments.domain.Instrument;
import com.noemmang.yoofinans.instruments.domain.InstrumentNotFoundException;
import com.noemmang.yoofinans.instruments.domain.InstrumentType;
import com.noemmang.yoofinans.marketdata.application.MarketPriceRepository;
import com.noemmang.yoofinans.marketdata.domain.MarketPrice;
import com.noemmang.yoofinans.marketdata.domain.ValidationStatus;
import com.noemmang.yoofinans.portfolio.application.PortfolioService;
import com.noemmang.yoofinans.portfolio.domain.Portfolio;
import com.noemmang.yoofinans.trading.domain.CurrencyMismatchException;
import com.noemmang.yoofinans.trading.domain.FundOrder;
import com.noemmang.yoofinans.trading.domain.FundRequiresOrderException;
import com.noemmang.yoofinans.trading.domain.Holding;
import com.noemmang.yoofinans.trading.domain.Transfer;
import com.noemmang.yoofinans.trading.domain.SameFundTransferException;
import com.noemmang.yoofinans.trading.domain.InstrumentNotAFundException;
import com.noemmang.yoofinans.trading.domain.InsufficientSharesException;
import com.noemmang.yoofinans.trading.domain.NoPriceAvailableException;
import com.noemmang.yoofinans.trading.domain.PriceNotReliableException;
import com.noemmang.yoofinans.trading.domain.TradeDateBeforeLastTradeException;
import com.noemmang.yoofinans.trading.domain.Transaction;
import com.noemmang.yoofinans.trading.domain.TransactionPage;
import com.noemmang.yoofinans.trading.domain.TransactionType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Casos de uso de compra, venta e historial; el usuario siempre sale del token y una cartera ajena responde como inexistente
// Toda operación bloquea primero la fila de la cartera y cambia posición e historial en la misma transacción: o se guarda todo o nada
@Service
@Transactional
public class TradingService {

    static final int PAGE_SIZE = 10;
    private static final int MAX_PAGE = 100_000;

    private final PortfolioService portfolioService;
    private final InstrumentRepository instrumentRepository;
    private final MarketPriceRepository marketPriceRepository;
    private final TransactionRepository transactionRepository;
    private final HoldingRepository holdingRepository;
    private final FundOrderRepository fundOrderRepository;

    public TradingService(PortfolioService portfolioService, InstrumentRepository instrumentRepository,
                          MarketPriceRepository marketPriceRepository, TransactionRepository transactionRepository,
                          HoldingRepository holdingRepository, FundOrderRepository fundOrderRepository) {
        this.portfolioService = portfolioService;
        this.instrumentRepository = instrumentRepository;
        this.marketPriceRepository = marketPriceRepository;
        this.transactionRepository = transactionRepository;
        this.holdingRepository = holdingRepository;
        this.fundOrderRepository = fundOrderRepository;
    }

    // Compra por importe al cierre de la fecha indicada (o de la última sesión si tradeDate es null); cuenta como dinero aportado (importe más comisión), sin límite de saldo
    // Lanza PortfolioNotFound, InstrumentNotFound, NoPriceAvailable, PriceNotReliable, CurrencyMismatch o AmountTooSmall
    public Transaction buy(Long userId, Long portfolioId, Long instrumentId, BigDecimal amount, LocalDate tradeDate) {
        Portfolio portfolio = portfolioService.getForUpdate(userId, portfolioId);
        MarketPrice price = executionPrice(portfolio, instrumentId, tradeDate);
        return recordBuy(portfolio, instrumentId, price, amount);
    }

    // Guarda una compra a un precio ya elegido; quien llama tiene bloqueada la cartera y ha comprobado el precio
    // No exige orden de fechas (los planes compran en el pasado): añadir compras nunca deja una venta sin participaciones
    public Transaction recordBuy(Portfolio portfolio, Long instrumentId, MarketPrice price, BigDecimal amount) {
        return record(Transaction.buy(portfolio.id(), instrumentId, price.priceDate(), price.closePrice(),
                price.source(), price.currency(), amount, portfolio.fees()));
    }

    // Guarda una operación ya calculada y actualiza la posición; quien llama tiene bloqueada la cartera
    public Transaction record(Transaction transaction) {
        Long portfolioId = transaction.portfolioId();
        Long instrumentId = transaction.instrumentId();
        Optional<Holding> holding = holdingRepository.findByPortfolioIdAndInstrumentId(portfolioId, instrumentId);
        if (transaction.type().addsShares()) {
            holdingRepository.save(holding.map(existing -> existing.add(transaction.shares()))
                    .orElseGet(() -> Holding.open(portfolioId, instrumentId, transaction.shares())));
        } else {
            Holding current = holding.orElseThrow(InsufficientSharesException::new);
            Holding remaining = current.remove(transaction.shares());
            if (remaining.isEmpty()) {
                holdingRepository.delete(current.id());
            } else {
                holdingRepository.save(remaining);
            }
        }
        return transactionRepository.save(transaction);
    }

    // Venta de participaciones (todas o parte) al cierre de la fecha indicada (o de la última sesión si es null); cuenta como dinero retirado el importe menos la comisión
    // Lanza PortfolioNotFound, InstrumentNotFound, NoPriceAvailable, PriceNotReliable, CurrencyMismatch, TradeDateBeforeLastTrade, InsufficientShares, AmountTooSmall, CommissionExceedsProceeds o FundRequiresOrder
    public Transaction sell(Long userId, Long portfolioId, Long instrumentId, BigDecimal shares, LocalDate tradeDate) {
        Portfolio portfolio = portfolioService.getForUpdate(userId, portfolioId);
        MarketPrice price = executionPrice(portfolio, instrumentId, tradeDate);
        ensureNotBeforeLastTrade(portfolioId, instrumentId, price.priceDate());
        if (shares.compareTo(available(portfolioId, instrumentId).shares()) > 0) {
            throw new InsufficientSharesException();
        }
        return record(Transaction.sell(portfolioId, instrumentId, price.priceDate(), price.closePrice(),
                price.source(), price.currency(), shares, portfolio.fees()));
    }

    // Venta de un porcentaje de lo disponible; las participaciones se calculan con la cartera ya bloqueada
    // Lanza lo mismo que sell, y AmountTooSmall si el porcentaje no llega a ninguna participación
    public Transaction sellPercent(Long userId, Long portfolioId, Long instrumentId, BigDecimal percent, LocalDate tradeDate) {
        portfolioService.getForUpdate(userId, portfolioId);
        BigDecimal shares = available(portfolioId, instrumentId).portion(percent);
        if (shares.signum() == 0) {
            throw new AmountTooSmallException();
        }
        return sell(userId, portfolioId, instrumentId, shares, tradeDate);
    }

    // Traspaso con fecha entre dos fondos: mueve el importe sin vender, al valor de esa sesión y sin comisión
    // Las participaciones salen de shares o, si percent no es null, de ese porcentaje de lo disponible
    // Lanza lo mismo que sell, InstrumentNotAFund y SameFundTransfer; devuelve la salida y la entrada ya guardadas
    public Transfer transfer(Long userId, Long portfolioId, Long fromInstrumentId, Long toInstrumentId,
                             BigDecimal shares, BigDecimal percent, LocalDate tradeDate) {
        Portfolio portfolio = portfolioService.getForUpdate(userId, portfolioId);
        ensureTransferable(fromInstrumentId, toInstrumentId);
        MarketPrice from = executionPrice(portfolio, fromInstrumentId, tradeDate);
        MarketPrice to = executionPrice(portfolio, toInstrumentId, tradeDate);
        ensureNotBeforeLastTrade(portfolioId, fromInstrumentId, from.priceDate());
        Holding available = available(portfolioId, fromInstrumentId);
        BigDecimal quantity = percent == null ? shares : available.portion(percent);
        if (quantity.signum() == 0) {
            throw new AmountTooSmallException();
        }
        if (quantity.compareTo(available.shares()) > 0) {
            throw new InsufficientSharesException();
        }
        return recordTransfer(Transfer.of(portfolioId, fromInstrumentId, toInstrumentId, from.priceDate(),
                from.closePrice(), from.source(), to.closePrice(), to.source(), from.currency(), quantity));
    }

    // Guarda primero la salida y después la entrada enlazada con ella; quien llama tiene bloqueada la cartera
    public Transfer recordTransfer(Transfer transfer) {
        Transaction out = record(transfer.out());
        return new Transfer(out, record(transfer.in().linkedTo(out.id())));
    }

    // Solo se traspasa entre dos fondos distintos: un ETF tiene que venderse
    public void ensureTransferable(Long fromInstrumentId, Long toInstrumentId) {
        if (fromInstrumentId.equals(toInstrumentId)) {
            throw new SameFundTransferException();
        }
        for (Long instrumentId : List.of(fromInstrumentId, toInstrumentId)) {
            Instrument instrument = instrumentRepository.findById(instrumentId)
                    .orElseThrow(() -> new InstrumentNotFoundException(instrumentId));
            if (instrument.getInstrumentType() != InstrumentType.FUND) {
                throw new InstrumentNotAFundException();
            }
        }
    }

    // Participaciones que hay en la posición; cero si no existe
    @Transactional(readOnly = true)
    public BigDecimal heldShares(Long portfolioId, Long instrumentId) {
        return holdingRepository.findByPortfolioIdAndInstrumentId(portfolioId, instrumentId)
                .map(Holding::shares).orElse(BigDecimal.ZERO);
    }

    // Posición descontando lo reservado por ventas pendientes; lanza InsufficientShares si no hay posición
    public Holding available(Long portfolioId, Long instrumentId) {
        Holding holding = holdingRepository.findByPortfolioIdAndInstrumentId(portfolioId, instrumentId)
                .orElseThrow(InsufficientSharesException::new);
        BigDecimal reserved = fundOrderRepository.findPendingSells(portfolioId, instrumentId).stream()
                .map(FundOrder::shares).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new Holding(holding.id(), portfolioId, instrumentId, holding.shares().subtract(reserved));
    }

    // Página del historial de una cartera del usuario, de lo más reciente a lo más antiguo; type e instrumentId null no filtran
    // Una página negativa o desmesurada se ajusta al rango admitido
    @Transactional(readOnly = true)
    public TransactionPage listTransactions(Long userId, Long portfolioId, TransactionType type, Long instrumentId, int page) {
        portfolioService.getFor(userId, portfolioId);
        int safePage = Math.min(Math.max(page, 0), MAX_PAGE);
        return transactionRepository.findPage(portfolioId, type, instrumentId, safePage, PAGE_SIZE);
    }

    // Posiciones actuales de una cartera del usuario
    @Transactional(readOnly = true)
    public List<Holding> listHoldings(Long userId, Long portfolioId) {
        portfolioService.getFor(userId, portfolioId);
        return holdingRepository.findAllByPortfolioId(portfolioId);
    }

    // Precio de ejecución: el cierre vigente de la fecha pedida o, sin fecha, el de la última sesión guardada; nunca se inventa ni se rellena un hueco
    private MarketPrice executionPrice(Portfolio portfolio, Long instrumentId, LocalDate tradeDate) {
        Instrument instrument = instrumentRepository.findById(instrumentId)
                .orElseThrow(() -> new InstrumentNotFoundException(instrumentId));
        // Sin fecha, un fondo aún no tiene precio conocido: hay que dar una orden
        if (tradeDate == null && instrument.getInstrumentType() == InstrumentType.FUND) {
            throw new FundRequiresOrderException();
        }
        Optional<MarketPrice> found = tradeDate == null
                ? marketPriceRepository.findLatestByInstrumentId(instrumentId)
                : marketPriceRepository.findByInstrumentIdAndPriceDate(instrumentId, tradeDate);
        MarketPrice price = found.orElseThrow(NoPriceAvailableException::new);
        if (price.validationStatus() == ValidationStatus.SUSPECT) {
            throw new PriceNotReliableException();
        }
        if (!price.currency().equals(portfolio.currency())) {
            throw new CurrencyMismatchException();
        }
        return price;
    }

    // Una venta no puede ser anterior a la última operación de ese instrumento: vendería participaciones que aún no tenía
    private void ensureNotBeforeLastTrade(Long portfolioId, Long instrumentId, LocalDate executionDate) {
        Optional<LocalDate> last = transactionRepository.findLastExecutionDate(portfolioId, instrumentId);
        if (last.isPresent() && executionDate.isBefore(last.get())) {
            throw new TradeDateBeforeLastTradeException();
        }
    }
}
