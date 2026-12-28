package com.noemmang.yoofinans.marketdata.application;

import com.noemmang.yoofinans.instruments.application.InstrumentRepository;
import com.noemmang.yoofinans.instruments.domain.InstrumentNotFoundException;
import com.noemmang.yoofinans.marketdata.domain.InvalidComparisonException;
import com.noemmang.yoofinans.marketdata.domain.MarketPrice;
import com.noemmang.yoofinans.marketdata.domain.PriceComparison;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso de la comparación histórica de 2 o 3 instrumentos
@Service
@Transactional(readOnly = true)
public class PriceComparisonService {

    private static final LocalDate MIN_DATE = LocalDate.of(1900, 1, 1);
    private static final LocalDate MAX_DATE = LocalDate.of(2999, 12, 31);

    private final InstrumentRepository instrumentRepository;
    private final MarketPriceRepository marketPriceRepository;

    public PriceComparisonService(InstrumentRepository instrumentRepository, MarketPriceRepository marketPriceRepository) {
        this.instrumentRepository = instrumentRepository;
        this.marketPriceRepository = marketPriceRepository;
    }

    // Lanza InvalidComparisonException o InstrumentNotFoundException
    public PriceComparison compare(List<Long> instrumentIds) {
        if (instrumentIds.size() < 2 || instrumentIds.size() > 3
                || instrumentIds.stream().distinct().count() != instrumentIds.size()) {
            throw new InvalidComparisonException();
        }
        Map<Long, List<MarketPrice>> prices = new LinkedHashMap<>();
        for (Long id : instrumentIds) {
            instrumentRepository.findById(id).orElseThrow(() -> new InstrumentNotFoundException(id));
            prices.put(id, marketPriceRepository.findByInstrumentIdBetween(id, MIN_DATE, MAX_DATE));
        }
        return PriceComparison.of(prices);
    }
}
