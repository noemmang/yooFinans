package com.noemmang.yoofinans.marketdata.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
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

// Reglas de la ingestión: fechas nuevas, marca de sospechoso, precios no positivos, correcciones de la fuente sin sobrescribir y aislamiento de fallos
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PriceIngestionServiceTest {

    @Mock InstrumentRepository instrumentRepository;
    @Mock PriceProvider priceProvider;
    @Mock MarketPriceRepository marketPriceRepository;
    @Mock PriceCorrectionListener correctionListener;

    private PriceIngestionService service;
    private Instrument instrument;

    @BeforeEach
    void setUp() {
        instrument = mockInstrument(1L, "SXR8");
        when(instrumentRepository.findAll()).thenReturn(List.of(instrument));
        when(priceProvider.sourceName()).thenReturn("TEST");
        when(priceProvider.supports("XETR")).thenReturn(true);
        service = new PriceIngestionService(instrumentRepository, List.of(priceProvider), marketPriceRepository, correctionListener);
    }

    // Crea un instrumento simulado de Xetra en euros con ese id y ticker
    private Instrument mockInstrument(Long id, String ticker) {
        Instrument mocked = mock(Instrument.class);
        when(mocked.getId()).thenReturn(id);
        when(mocked.getTicker()).thenReturn(ticker);
        when(mocked.getExchangeMic()).thenReturn("XETR");
        when(mocked.getCurrency()).thenReturn("EUR");
        return mocked;
    }

    @Test
    void asksTheSourceThatCoversTheExchangeOfEachInstrument() {
        PriceProvider funds = mock(PriceProvider.class);
        Instrument fund = mockInstrument(2L, "IE00B03HCZ61");
        when(fund.getExchangeMic()).thenReturn("XXXX");
        when(funds.supports("XXXX")).thenReturn(true);
        when(instrumentRepository.findAll()).thenReturn(List.of(fund));
        service = new PriceIngestionService(instrumentRepository, List.of(priceProvider, funds), marketPriceRepository, correctionListener);

        service.ingestAll();

        verify(funds).fetchDailyCloses("IE00B03HCZ61", "XXXX");
        verify(priceProvider, never()).fetchDailyCloses("IE00B03HCZ61", "XXXX");
    }

    @Test
    void theSourceFixedInTheInstrumentWinsOverTheExchange() {
        PriceProvider fixed = mock(PriceProvider.class);
        when(fixed.sourceName()).thenReturn("EODHD");
        when(instrument.getPriceSource()).thenReturn("EODHD");
        service = new PriceIngestionService(instrumentRepository, List.of(priceProvider, fixed), marketPriceRepository, correctionListener);

        service.ingestAll();

        verify(fixed).fetchDailyCloses("SXR8", "XETR");
        verify(priceProvider, never()).fetchDailyCloses("SXR8", "XETR");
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
        verify(marketPriceRepository, never()).saveCorrections(any());
    }

    @Test
    void discardsNonPositivePrices() {
        LocalDate valid = LocalDate.of(2026, 12, 3);
        when(priceProvider.fetchDailyCloses("SXR8", "XETR")).thenReturn(List.of(
                new DailyClose(LocalDate.of(2026, 12, 1), BigDecimal.ZERO),
                new DailyClose(LocalDate.of(2026, 12, 2), new BigDecimal("-5")),
                new DailyClose(valid, new BigDecimal("100"))));
        when(marketPriceRepository.findClosesByInstrumentId(1L)).thenReturn(Map.of());

        service.ingestAll();

        ArgumentCaptor<List<MarketPrice>> saved = ArgumentCaptor.forClass(List.class);
        verify(marketPriceRepository).saveAll(saved.capture());
        assertEquals(1, saved.getValue().size());
        assertEquals(valid, saved.getValue().get(0).priceDate());
    }

    @Test
    void savesACorrectionAsACorrectionInsteadOfANewDate() {
        LocalDate day = LocalDate.of(2026, 12, 1);
        when(priceProvider.fetchDailyCloses("SXR8", "XETR")).thenReturn(List.of(
                new DailyClose(day, new BigDecimal("101.00"))));
        when(marketPriceRepository.findClosesByInstrumentId(1L)).thenReturn(Map.of(day, new BigDecimal("100.00")));

        service.ingestAll();

        ArgumentCaptor<List<MarketPrice>> saved = ArgumentCaptor.forClass(List.class);
        ArgumentCaptor<List<MarketPrice>> corrections = ArgumentCaptor.forClass(List.class);
        verify(marketPriceRepository).saveAll(saved.capture());
        verify(marketPriceRepository).saveCorrections(corrections.capture());
        assertTrue(saved.getValue().isEmpty());
        assertEquals(1, corrections.getValue().size());
        assertEquals(day, corrections.getValue().get(0).priceDate());
        assertEquals(0, new BigDecimal("101.00").compareTo(corrections.getValue().get(0).closePrice()));
        assertEquals("TEST", corrections.getValue().get(0).source());
    }

    @Test
    void ignoresAStoredPriceWhenTheSourceSendsTheSameValue() {
        LocalDate day = LocalDate.of(2026, 12, 1);
        when(priceProvider.fetchDailyCloses("SXR8", "XETR")).thenReturn(List.of(
                new DailyClose(day, new BigDecimal("100.000"))));
        when(marketPriceRepository.findClosesByInstrumentId(1L)).thenReturn(Map.of(day, new BigDecimal("100.00")));

        service.ingestAll();

        ArgumentCaptor<List<MarketPrice>> saved = ArgumentCaptor.forClass(List.class);
        ArgumentCaptor<List<MarketPrice>> corrections = ArgumentCaptor.forClass(List.class);
        verify(marketPriceRepository).saveAll(saved.capture());
        verify(marketPriceRepository).saveCorrections(corrections.capture());
        assertTrue(saved.getValue().isEmpty());
        assertTrue(corrections.getValue().isEmpty());
    }

    @Test
    void marksACorrectionSuspectWhenItJumpsMoreThanTwentyPercentFromThePreviousDay() {
        LocalDate day1 = LocalDate.of(2026, 12, 1);
        LocalDate day2 = LocalDate.of(2026, 12, 2);
        when(priceProvider.fetchDailyCloses("SXR8", "XETR")).thenReturn(List.of(
                new DailyClose(day1, new BigDecimal("100")), new DailyClose(day2, new BigDecimal("130"))));
        when(marketPriceRepository.findClosesByInstrumentId(1L)).thenReturn(Map.of(
                day1, new BigDecimal("100"), day2, new BigDecimal("101")));

        service.ingestAll();

        ArgumentCaptor<List<MarketPrice>> corrections = ArgumentCaptor.forClass(List.class);
        verify(marketPriceRepository).saveCorrections(corrections.capture());
        assertEquals(1, corrections.getValue().size());
        assertEquals(ValidationStatus.SUSPECT, corrections.getValue().get(0).validationStatus());
    }

    @Test
    void failureOfOneInstrumentDoesNotStopTheOthers() {
        Instrument second = mockInstrument(2L, "EUNL");
        LocalDate day = LocalDate.of(2026, 12, 1);
        when(instrumentRepository.findAll()).thenReturn(List.of(instrument, second));
        when(priceProvider.fetchDailyCloses("SXR8", "XETR")).thenThrow(new IllegalStateException("sin datos"));
        when(priceProvider.fetchDailyCloses("EUNL", "XETR")).thenReturn(List.of(
                new DailyClose(day, new BigDecimal("120"))));
        when(marketPriceRepository.findClosesByInstrumentId(2L)).thenReturn(Map.of());

        int failures = service.ingestAll();

        ArgumentCaptor<List<MarketPrice>> saved = ArgumentCaptor.forClass(List.class);
        verify(marketPriceRepository).saveAll(saved.capture());
        assertEquals(1, failures);
        assertEquals(2L, saved.getValue().get(0).instrumentId());
    }

    @Test
    void reportsTheLatestCorrectionAndHowManySessionsChanged() {
        LocalDate day1 = LocalDate.of(2026, 12, 1);
        LocalDate day2 = LocalDate.of(2026, 12, 2);
        when(priceProvider.fetchDailyCloses("SXR8", "XETR")).thenReturn(List.of(
                new DailyClose(day2, new BigDecimal("103")), new DailyClose(day1, new BigDecimal("101"))));
        when(marketPriceRepository.findClosesByInstrumentId(1L)).thenReturn(Map.of(
                day1, new BigDecimal("100"), day2, new BigDecimal("102")));

        service.ingestAll();

        verify(correctionListener).pricesCorrected(instrument, day2, new BigDecimal("102"), new BigDecimal("103"), 2);
    }
}
