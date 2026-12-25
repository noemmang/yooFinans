package com.noemmang.yoofinans.tax.application;

import com.noemmang.yoofinans.instruments.application.InstrumentRepository;
import com.noemmang.yoofinans.instruments.domain.Instrument;
import com.noemmang.yoofinans.instruments.domain.InstrumentNotFoundException;
import com.noemmang.yoofinans.portfolio.application.PortfolioService;
import com.noemmang.yoofinans.portfolio.domain.Portfolio;
import com.noemmang.yoofinans.tax.domain.TaxCalculator;
import com.noemmang.yoofinans.tax.domain.TaxReport;
import com.noemmang.yoofinans.trading.application.TransactionRepository;
import com.noemmang.yoofinans.trading.domain.Transaction;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso de la estimación fiscal de una cartera; se calcula del historial en cada petición y no guarda nada
@Service
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class TaxService {

    private final PortfolioService portfolioService;
    private final TransactionRepository transactionRepository;
    private final InstrumentRepository instrumentRepository;

    public TaxService(PortfolioService portfolioService, TransactionRepository transactionRepository,
                      InstrumentRepository instrumentRepository) {
        this.portfolioService = portfolioService;
        this.transactionRepository = transactionRepository;
        this.instrumentRepository = instrumentRepository;
    }

    // Devuelve la estimación de una cartera del usuario; lanza PortfolioNotFound si no es suya
    public TaxReport report(Long userId, Long portfolioId) {
        Portfolio portfolio = portfolioService.getFor(userId, portfolioId);
        List<Transaction> history = new ArrayList<>(transactionRepository.findAllByPortfolioId(portfolioId));
        Collections.reverse(history);
        Map<Long, TaxCalculator.Security> securities = new HashMap<>();
        for (Transaction tx : history) {
            securities.computeIfAbsent(tx.instrumentId(), this::security);
        }
        return TaxCalculator.estimate(portfolio.currency(), history, securities,
                LocalDate.now(ZoneId.of("Europe/Madrid")));
    }

    private TaxCalculator.Security security(Long instrumentId) {
        Instrument instrument = instrumentRepository.findById(instrumentId)
                .orElseThrow(() -> new InstrumentNotFoundException(instrumentId));
        return new TaxCalculator.Security(instrument.getIsin(), instrument.getInstrumentType(),
                instrument.getTicker(), instrument.getName());
    }
}
