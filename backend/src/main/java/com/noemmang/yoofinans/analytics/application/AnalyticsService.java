package com.noemmang.yoofinans.analytics.application;

import com.noemmang.yoofinans.analytics.domain.EvolutionCalculator;
import com.noemmang.yoofinans.analytics.domain.InstrumentEvolution;
import com.noemmang.yoofinans.analytics.domain.PortfolioEvolution;
import com.noemmang.yoofinans.analytics.domain.PortfolioSummary;
import com.noemmang.yoofinans.analytics.domain.PortfolioSummaryCalculator;
import com.noemmang.yoofinans.analytics.domain.PortfolioSummaryCalculator.Quote;
import com.noemmang.yoofinans.instruments.application.InstrumentRepository;
import com.noemmang.yoofinans.instruments.domain.Instrument;
import com.noemmang.yoofinans.instruments.domain.InstrumentNotFoundException;
import com.noemmang.yoofinans.marketdata.application.MarketPriceRepository;
import com.noemmang.yoofinans.marketdata.domain.MarketPrice;
import com.noemmang.yoofinans.portfolio.application.PortfolioService;
import com.noemmang.yoofinans.portfolio.domain.Portfolio;
import com.noemmang.yoofinans.trading.application.TransactionRepository;
import com.noemmang.yoofinans.trading.domain.NoPriceAvailableException;
import com.noemmang.yoofinans.trading.domain.Transaction;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

// Casos de uso del resumen y la evolución de una cartera; todas las lecturas ven la misma foto de la base aunque haya una operación a la vez
@Service
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class AnalyticsService {

    private final PortfolioService portfolioService;
    private final TransactionRepository transactionRepository;
    private final InstrumentRepository instrumentRepository;
    private final MarketPriceRepository marketPriceRepository;

    public AnalyticsService(PortfolioService portfolioService, TransactionRepository transactionRepository,
                            InstrumentRepository instrumentRepository, MarketPriceRepository marketPriceRepository) {
        this.portfolioService = portfolioService;
        this.transactionRepository = transactionRepository;
        this.instrumentRepository = instrumentRepository;
        this.marketPriceRepository = marketPriceRepository;
    }

    // Devuelve el resumen de una cartera del usuario; lanza PortfolioNotFound si no es suya
    public PortfolioSummary summary(Long userId, Long portfolioId) {
        Portfolio portfolio = portfolioService.getFor(userId, portfolioId);
        List<Transaction> history = chronologicalHistory(portfolioId);
        Map<Long, Quote> quotes = new HashMap<>();
        for (Transaction tx : history) {
            quotes.computeIfAbsent(tx.instrumentId(), this::quote);
        }
        return PortfolioSummaryCalculator.summarize(portfolio, history, quotes);
    }

    // Devuelve el valor y la ganancia sesión a sesión desde la primera operación; lanza PortfolioNotFound si la cartera no es suya
    public PortfolioEvolution evolution(Long userId, Long portfolioId) {
        Portfolio portfolio = portfolioService.getFor(userId, portfolioId);
        List<Transaction> history = chronologicalHistory(portfolioId);
        return EvolutionCalculator.evolve(portfolio, history, closesOf(history));
    }

    // Serie de un instrumento con los datos que lo identifican
    public record NamedEvolution(String ticker, String name, InstrumentEvolution evolution) {
    }

    // Devuelve cómo va cada instrumento de la cartera, incluidos los ya vendidos; lanza PortfolioNotFound si no es suya
    public List<NamedEvolution> instrumentEvolution(Long userId, Long portfolioId) {
        portfolioService.getFor(userId, portfolioId);
        List<Transaction> history = chronologicalHistory(portfolioId);
        return EvolutionCalculator.byInstrument(history, closesOf(history)).stream()
                .map(evolution -> {
                    Instrument instrument = instrumentRepository.findById(evolution.instrumentId())
                            .orElseThrow(() -> new InstrumentNotFoundException(evolution.instrumentId()));
                    return new NamedEvolution(instrument.getTicker(), instrument.getName(), evolution);
                })
                .toList();
    }

    // Cierres de cada instrumento del historial desde la primera operación
    private Map<Long, Map<LocalDate, BigDecimal>> closesOf(List<Transaction> history) {
        Map<Long, Map<LocalDate, BigDecimal>> closes = new HashMap<>();
        for (Transaction tx : history) {
            closes.computeIfAbsent(tx.instrumentId(), id -> closesSince(id, history.get(0).executionDate()));
        }
        return closes;
    }

    // Historial de la operación más antigua a la más reciente
    private List<Transaction> chronologicalHistory(Long portfolioId) {
        List<Transaction> history = new ArrayList<>(transactionRepository.findAllByPortfolioId(portfolioId));
        Collections.reverse(history);
        return history;
    }

    // Cierres vigentes de un instrumento desde una fecha, por fecha
    private Map<LocalDate, BigDecimal> closesSince(Long instrumentId, LocalDate from) {
        return marketPriceRepository.findByInstrumentIdBetween(instrumentId, from, LocalDate.of(9999, 12, 31)).stream()
                .collect(Collectors.toMap(MarketPrice::priceDate, MarketPrice::closePrice));
    }

    // Instrumento con su último cierre guardado; nunca se inventa un precio
    private Quote quote(Long instrumentId) {
        Instrument instrument = instrumentRepository.findById(instrumentId)
                .orElseThrow(() -> new InstrumentNotFoundException(instrumentId));
        MarketPrice price = marketPriceRepository.findLatestByInstrumentId(instrumentId)
                .orElseThrow(NoPriceAvailableException::new);
        return new Quote(instrument.getTicker(), instrument.getName(), price);
    }
}
