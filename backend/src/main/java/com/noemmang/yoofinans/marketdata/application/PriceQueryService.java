package com.noemmang.yoofinans.marketdata.application;

import com.noemmang.yoofinans.instruments.application.InstrumentRepository;
import com.noemmang.yoofinans.instruments.domain.InstrumentNotFoundException;
import com.noemmang.yoofinans.marketdata.domain.MarketPrice;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso de consulta: devuelve la evolución de precios de un instrumento, opcionalmente acotada por fechas
@Service
@Transactional(readOnly = true)
public class PriceQueryService {

    // Límites que sustituyen a un extremo del rango no indicado
    private static final LocalDate MIN_DATE = LocalDate.of(1900, 1, 1);
    private static final LocalDate MAX_DATE = LocalDate.of(2999, 12, 31);

    private final InstrumentRepository instrumentRepository;
    private final MarketPriceRepository marketPriceRepository;

    public PriceQueryService(InstrumentRepository instrumentRepository, MarketPriceRepository marketPriceRepository) {
        this.instrumentRepository = instrumentRepository;
        this.marketPriceRepository = marketPriceRepository;
    }

    // Devuelve los precios ordenados por fecha; from y to pueden ser null. Lanza InstrumentNotFoundException si no existe
    public List<MarketPrice> getPrices(Long instrumentId, LocalDate from, LocalDate to) {
        instrumentRepository.findById(instrumentId).orElseThrow(() -> new InstrumentNotFoundException(instrumentId));
        return marketPriceRepository.findByInstrumentIdBetween(instrumentId, from == null ? MIN_DATE : from,
                to == null ? MAX_DATE : to);
    }
}
