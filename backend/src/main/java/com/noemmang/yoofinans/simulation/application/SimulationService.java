package com.noemmang.yoofinans.simulation.application;

import com.noemmang.yoofinans.instruments.application.InstrumentRepository;
import com.noemmang.yoofinans.instruments.domain.InstrumentNotFoundException;
import com.noemmang.yoofinans.marketdata.application.MarketPriceRepository;
import com.noemmang.yoofinans.marketdata.domain.MarketPrice;
import com.noemmang.yoofinans.marketdata.domain.ValidationStatus;
import com.noemmang.yoofinans.portfolio.domain.FeeSchedule;
import com.noemmang.yoofinans.simulation.domain.ContributionFrequency;
import com.noemmang.yoofinans.simulation.domain.SimulationCalculator;
import com.noemmang.yoofinans.simulation.domain.SimulationException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Reúne los cierres comunes a los instrumentos elegidos y calcula la simulación; no guarda nada
@Service
@Transactional(readOnly = true)
public class SimulationService {

    private final InstrumentRepository instruments;
    private final MarketPriceRepository prices;

    public SimulationService(InstrumentRepository instruments, MarketPriceRepository prices) {
        this.instruments = instruments;
        this.prices = prices;
    }

    public SimulationCalculator.Result simulate(BigDecimal amount, ContributionFrequency frequency,
                                                Map<Long, BigDecimal> percents, FeeSchedule fee, LocalDate from, LocalDate to) {
        TreeMap<LocalDate, Map<Long, BigDecimal>> closes = new TreeMap<>();
        for (Long id : percents.keySet()) {
            var instrument = instruments.findById(id).orElseThrow(() -> new InstrumentNotFoundException(id));
            if (!"EUR".equals(instrument.getCurrency())) {
                throw new SimulationException("CURRENCY_MISMATCH");
            }
            for (MarketPrice price : prices.findByInstrumentIdBetween(id, from, to)) {
                if (price.validationStatus() == ValidationStatus.SUSPECT) {
                    throw new SimulationException("PRICE_NOT_RELIABLE");
                }
                closes.computeIfAbsent(price.priceDate(), d -> new HashMap<>()).put(id, price.closePrice());
            }
        }
        // Solo valen las sesiones en las que todos tienen precio
        closes.values().removeIf(session -> session.size() < percents.size());
        return SimulationCalculator.simulate(amount, frequency, percents, fee, closes);
    }
}
