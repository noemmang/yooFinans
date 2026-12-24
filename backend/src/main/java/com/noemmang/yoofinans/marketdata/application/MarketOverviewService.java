package com.noemmang.yoofinans.marketdata.application;

import com.noemmang.yoofinans.instruments.application.InstrumentRepository;
import com.noemmang.yoofinans.instruments.domain.Instrument;
import com.noemmang.yoofinans.marketdata.domain.MarketPrice;
import com.noemmang.yoofinans.marketdata.domain.PriceTrend;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso del listado de mercado: cada instrumento del catálogo con su último cierre y variaciones
@Service
@Transactional(readOnly = true)
public class MarketOverviewService {

    private final InstrumentRepository instrumentRepository;
    private final MarketPriceRepository marketPriceRepository;

    public MarketOverviewService(InstrumentRepository instrumentRepository, MarketPriceRepository marketPriceRepository) {
        this.instrumentRepository = instrumentRepository;
        this.marketPriceRepository = marketPriceRepository;
    }

    // Un instrumento y su tendencia; trend es null si todavía no tiene precios válidos
    public record Quote(Instrument instrument, PriceTrend trend) {
    }

    // Devuelve todo el catálogo; dos consultas por instrumento, suficiente mientras el catálogo sea pequeño
    public List<Quote> overview() {
        return instrumentRepository.findAll().stream()
                .map(instrument -> new Quote(instrument, trendOf(instrument.getId())))
                .toList();
    }

    // Lee solo lo necesario: tres meses antes del último precio, con dos semanas de margen
    private PriceTrend trendOf(Long instrumentId) {
        MarketPrice latest = marketPriceRepository.findLatestByInstrumentId(instrumentId).orElse(null);
        if (latest == null) {
            return null;
        }
        List<MarketPrice> prices = marketPriceRepository.findByInstrumentIdBetween(instrumentId,
                latest.priceDate().minusMonths(3).minusDays(14), latest.priceDate());
        return PriceTrend.of(prices).orElse(null);
    }
}
