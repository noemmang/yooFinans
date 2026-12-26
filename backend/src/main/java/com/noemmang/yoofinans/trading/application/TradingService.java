package com.noemmang.yoofinans.trading.application;

import com.noemmang.yoofinans.trading.domain.AmountTooSmallException;
import com.noemmang.yoofinans.instruments.application.InstrumentRepository;
import com.noemmang.yoofinans.instruments.domain.InstrumentNotFoundException;
import com.noemmang.yoofinans.marketdata.application.MarketPriceRepository;
import com.noemmang.yoofinans.marketdata.domain.MarketPrice;
import com.noemmang.yoofinans.marketdata.domain.ValidationStatus;
import com.noemmang.yoofinans.portfolio.application.PortfolioService;
import com.noemmang.yoofinans.portfolio.domain.Portfolio;
import com.noemmang.yoofinans.trading.domain.CurrencyMismatchException;
import com.noemmang.yoofinans.trading.domain.Holding;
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

    public TradingService(PortfolioService portfolioService, InstrumentRepository instrumentRepository,
                          MarketPriceRepository marketPriceRepository, TransactionRepository transactionRepository,
                          HoldingRepository holdingRepository) {
        this.portfolioService = portfolioService;
        this.instrumentRepository = instrumentRepository;
        this.marketPriceRepository = marketPriceRepository;
        this.transactionRepository = transactionRepository;
        this.holdingRepository = holdingRepository;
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
        Long portfolioId = portfolio.id();
        Transaction transaction = Transaction.buy(portfolioId, instrumentId, price.priceDate(), price.closePrice(),
                price.source(), price.currency(), amount, portfolio.fees());

        Holding holding = holdingRepository.findByPortfolioIdAndInstrumentId(portfolioId, instrumentId)
                .map(existing -> existing.add(transaction.shares()))
                .orElseGet(() -> Holding.open(portfolioId, instrumentId, transaction.shares()));
        holdingRepository.save(holding);
        return transactionRepository.save(transaction);
    }

    // Venta de participaciones (todas o parte) al cierre de la fecha indicada (o de la última sesión si es null); cuenta como dinero retirado el importe menos la comisión
    // Lanza PortfolioNotFound, InstrumentNotFound, NoPriceAvailable, PriceNotReliable, CurrencyMismatch, TradeDateBeforeLastTrade, InsufficientShares, AmountTooSmall o CommissionExceedsProceeds
    public Transaction sell(Long userId, Long portfolioId, Long instrumentId, BigDecimal shares, LocalDate tradeDate) {
        Portfolio portfolio = portfolioService.getForUpdate(userId, portfolioId);
        MarketPrice price = executionPrice(portfolio, instrumentId, tradeDate);
        ensureNotBeforeLastTrade(portfolioId, instrumentId, price.priceDate());

        Holding holding = holdingRepository.findByPortfolioIdAndInstrumentId(portfolioId, instrumentId)
                .orElseThrow(InsufficientSharesException::new);
        Holding remaining = holding.remove(shares);
        Transaction transaction = Transaction.sell(portfolioId, instrumentId, price.priceDate(), price.closePrice(),
                price.source(), price.currency(), shares, portfolio.fees());

        if (remaining.isEmpty()) {
            holdingRepository.delete(holding.id());
        } else {
            holdingRepository.save(remaining);
        }
        return transactionRepository.save(transaction);
    }

    // Venta de un porcentaje de la posición; las participaciones se calculan con la cartera ya bloqueada
    // Lanza lo mismo que sell, y AmountTooSmall si el porcentaje no llega a ninguna participación
    public Transaction sellPercent(Long userId, Long portfolioId, Long instrumentId, BigDecimal percent, LocalDate tradeDate) {
        portfolioService.getForUpdate(userId, portfolioId);
        BigDecimal shares = holdingRepository.findByPortfolioIdAndInstrumentId(portfolioId, instrumentId)
                .orElseThrow(InsufficientSharesException::new)
                .portion(percent);
        if (shares.signum() == 0) {
            throw new AmountTooSmallException();
        }
        return sell(userId, portfolioId, instrumentId, shares, tradeDate);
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
        instrumentRepository.findById(instrumentId).orElseThrow(() -> new InstrumentNotFoundException(instrumentId));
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
