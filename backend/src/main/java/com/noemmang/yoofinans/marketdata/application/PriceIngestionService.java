package com.noemmang.yoofinans.marketdata.application;

import com.noemmang.yoofinans.instruments.application.InstrumentRepository;
import com.noemmang.yoofinans.instruments.domain.Instrument;
import com.noemmang.yoofinans.marketdata.domain.DailyClose;
import com.noemmang.yoofinans.marketdata.domain.MarketPrice;
import com.noemmang.yoofinans.marketdata.domain.ValidationStatus;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

// Caso de uso de ingestión: descarga los cierres de cada instrumento, guarda los de fechas nuevas y registra las correcciones de la fuente
// Solo con el perfil ingestion, igual que la fuente de precios de la que depende
@Service
@Profile("ingestion")
public class PriceIngestionService {

    private static final Logger log = LoggerFactory.getLogger(PriceIngestionService.class);

    // Un salto diario mayor que este porcentaje marca el precio como sospechoso
    private static final BigDecimal SUSPECT_DAILY_CHANGE = new BigDecimal("0.20");

    private final InstrumentRepository instrumentRepository;
    private final List<PriceProvider> priceProviders;
    private final MarketPriceRepository marketPriceRepository;

    private final PriceCorrectionListener correctionListener;

    public PriceIngestionService(InstrumentRepository instrumentRepository, List<PriceProvider> priceProviders,
                                 MarketPriceRepository marketPriceRepository,
                                 PriceCorrectionListener correctionListener) {
        this.instrumentRepository = instrumentRepository;
        this.priceProviders = priceProviders;
        this.marketPriceRepository = marketPriceRepository;
        this.correctionListener = correctionListener;
    }

    // Ingiere todos los instrumentos del catálogo; un fallo no corta a los demás. Devuelve cuántos han fallado
    public int ingestAll() {
        int failures = 0;
        for (Instrument instrument : instrumentRepository.findAll()) {
            try {
                ingest(instrument);
            } catch (RuntimeException e) {
                failures++;
                log.error("Fallo al ingerir {}: {}", instrument.getTicker(), e.getMessage());
            }
        }
        return failures;
    }

    // Descarga la serie de un instrumento: guarda las fechas nuevas y, si la fuente ha cambiado un cierre ya guardado, lo guarda como vigente conservando el anterior
    private void ingest(Instrument instrument) {
        PriceProvider priceProvider = providerFor(instrument);
        List<DailyClose> closes = priceProvider.fetchDailyCloses(instrument.getTicker(), instrument.getExchangeMic())
                .stream().sorted(Comparator.comparing(DailyClose::date)).toList();
        Map<LocalDate, BigDecimal> stored = marketPriceRepository.findClosesByInstrumentId(instrument.getId());

        List<MarketPrice> newPrices = new ArrayList<>();
        List<MarketPrice> corrections = new ArrayList<>();
        DailyClose previous = null;
        for (DailyClose close : closes) {
            if (close.closePrice().signum() <= 0) {
                log.warn("Precio no positivo descartado en {} el {}", instrument.getTicker(), close.date());
                continue;
            }
            BigDecimal storedClose = stored.get(close.date());
            MarketPrice price = new MarketPrice(instrument.getId(), close.date(), close.closePrice(),
                    instrument.getCurrency(), priceProvider.sourceName(), statusOf(previous, close));
            if (storedClose == null) {
                newPrices.add(price);
            } else if (storedClose.compareTo(close.closePrice().setScale(6, RoundingMode.HALF_UP)) != 0) {
                log.warn("La fuente corrige {} del {}: guardado {}, ahora {}", instrument.getTicker(), close.date(),
                        storedClose, close.closePrice());
                corrections.add(price);
            }
            previous = close;
        }
        marketPriceRepository.saveAll(newPrices);
        marketPriceRepository.saveCorrections(corrections);
        if (!corrections.isEmpty()) {
            // La serie va ordenada por fecha: la última corrección es la más reciente
            MarketPrice latest = corrections.getLast();
            correctionListener.pricesCorrected(instrument, latest.priceDate(), stored.get(latest.priceDate()),
                    latest.closePrice(), corrections.size());
        }
        log.info("{}: {} precios recibidos, {} nuevos, {} corregidos", instrument.getTicker(), closes.size(),
                newPrices.size(), corrections.size());
    }

    // La fuente fijada en el instrumento manda; sin ella, la primera que cubre su bolsa. Sin ninguna, falla solo ese instrumento
    private PriceProvider providerFor(Instrument instrument) {
        String source = instrument.getPriceSource();
        String exchangeMic = instrument.getExchangeMic();
        return priceProviders.stream()
                .filter(provider -> source == null ? provider.supports(exchangeMic) : provider.sourceName().equals(source))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Sin fuente de precios para la bolsa " + exchangeMic));
    }

    // Marca SUSPECT si el cierre se aleja más del umbral respecto al día anterior de la serie
    private ValidationStatus statusOf(DailyClose previous, DailyClose current) {
        if (previous == null) {
            return ValidationStatus.VALID;
        }
        BigDecimal change = current.closePrice().subtract(previous.closePrice()).abs()
                .divide(previous.closePrice(), 6, RoundingMode.HALF_UP);
        return change.compareTo(SUSPECT_DAILY_CHANGE) > 0 ? ValidationStatus.SUSPECT : ValidationStatus.VALID;
    }
}
