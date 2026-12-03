package com.noemmang.yoofinans.marketdata.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.noemmang.yoofinans.instruments.application.InstrumentRepository;
import com.noemmang.yoofinans.instruments.domain.Instrument;
import com.noemmang.yoofinans.marketdata.domain.DailyClose;
import com.noemmang.yoofinans.marketdata.domain.MarketPrice;
import com.noemmang.yoofinans.marketdata.domain.ValidationStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

// Reglas de la ingestión: solo fechas nuevas, marca de sospechoso y aislamiento de fallos
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PriceIngestionServiceTest {

    @Mock InstrumentRepository instrumentRepository;
    @Mock PriceProvider priceProvider;
    @Mock MarketPriceRepository marketPriceRepository;

    private PriceIngestionService service;
    private Instrument instrument;

    @BeforeEach
    void setUp() {
        instrument = mock(Instrument.class);
        when(instrument.getId()).thenReturn(1L);
        when(instrument.getTicker()).thenReturn("SXR8");
        when(instrument.getExchangeMic()).thenReturn("XETR");
        when(instrument.getCurrency()).thenReturn("EUR");
        when(instrumentRepository.findAll()).thenReturn(List.of(instrument));
        when(priceProvider.sourceName()).thenReturn("TEST");
        service = new PriceIngestionService(instrumentRepository, priceProvider, marketPriceRepository);
    }

    @Test
    void savesOnlyDatesNotStoredYet() {
        LocalDate stored = LocalDate.of(2026, 12, 1);
        LocalDate fresh = LocalDate.of(2026, 12, 2);
        when(priceProvider.fetchDailyCloses("SXR8", "XETR")).thenReturn(List.of(
                new DailyClose(stored, new BigDecimal("735.82")), new DailyClose(fresh, new BigDecimal("737.48"))));
        when(marketPriceRepository.findClosesByInstrumentId(1L)).thenReturn(Map.of(stored, new BigDecimal("735.82")));

        int failures = service.ingestAll();

        ArgumentCaptor<List<MarketPrice>> saved = ArgumentCaptor.forClass(List.class);
        verify(marketPriceRepository).saveAll(saved.capture());
        assertEquals(0, failures);
        assertEquals(1, saved.getValue().size());
        assertEquals(fresh, saved.getValue().get(0).priceDate());
        assertEquals(ValidationStatus.VALID, saved.getValue().get(0).validationStatus());
    }

    @Test
    void marksSuspectWhenDailyChangeExceedsTwentyPercent() {
        when(priceProvider.fetchDailyCloses("SXR8", "XETR")).thenReturn(List.of(
                new DailyClose(LocalDate.of(2026, 12, 1), new BigDecimal("100")),
                new DailyClose(LocalDate.of(2026, 12, 2), new BigDecimal("130"))));
        when(marketPriceRepository.findClosesByInstrumentId(1L)).thenReturn(Map.of());

        service.ingestAll();

        ArgumentCaptor<List<MarketPrice>> saved = ArgumentCaptor.forClass(List.class);
        verify(marketPriceRepository).saveAll(saved.capture());
        assertEquals(ValidationStatus.VALID, saved.getValue().get(0).validationStatus());
        assertEquals(ValidationStatus.SUSPECT, saved.getValue().get(1).validationStatus());
    }

    @Test
    void countsFailureAndSavesNothingWhenProviderFails() {
        when(priceProvider.fetchDailyCloses("SXR8", "XETR")).thenThrow(new IllegalStateException("sin datos"));

        int failures = service.ingestAll();

        assertEquals(1, failures);
        verify(marketPriceRepository, never()).saveAll(any());
    }
}
