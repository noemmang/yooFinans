package com.noemmang.yoofinans.marketdata.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.noemmang.yoofinans.instruments.application.InstrumentRepository;
import com.noemmang.yoofinans.instruments.domain.Instrument;
import com.noemmang.yoofinans.instruments.domain.InstrumentNotFoundException;
import com.noemmang.yoofinans.marketdata.domain.MarketPrice;
import com.noemmang.yoofinans.marketdata.domain.ValidationStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

// Reglas de la consulta: instrumento existente, rango por defecto y paso de fechas al puerto
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PriceQueryServiceTest {

    @Mock InstrumentRepository instrumentRepository;
    @Mock MarketPriceRepository marketPriceRepository;

    private PriceQueryService service;

    @BeforeEach
    void setUp() {
        service = new PriceQueryService(instrumentRepository, marketPriceRepository);
    }

    @Test
    void returnsStoredPricesWithOpenRangeWhenNoDatesGiven() {
        MarketPrice price = new MarketPrice(1L, LocalDate.of(2026, 12, 2), new BigDecimal("737.48"), "EUR", "TEST",
                ValidationStatus.VALID);
        when(instrumentRepository.findById(1L)).thenReturn(Optional.of(mock(Instrument.class)));
        when(marketPriceRepository.findByInstrumentIdBetween(1L, LocalDate.of(1900, 1, 1), LocalDate.of(2999, 12, 31)))
                .thenReturn(List.of(price));

        assertEquals(List.of(price), service.getPrices(1L, null, null));
    }

    @Test
    void passesGivenDatesToTheRepository() {
        LocalDate from = LocalDate.of(2026, 11, 1);
        LocalDate to = LocalDate.of(2026, 11, 30);
        when(instrumentRepository.findById(1L)).thenReturn(Optional.of(mock(Instrument.class)));
        when(marketPriceRepository.findByInstrumentIdBetween(1L, from, to)).thenReturn(List.of());

        assertEquals(List.of(), service.getPrices(1L, from, to));
        verify(marketPriceRepository).findByInstrumentIdBetween(1L, from, to);
    }

    @Test
    void throwsNotFoundWhenInstrumentDoesNotExist() {
        when(instrumentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(InstrumentNotFoundException.class, () -> service.getPrices(99L, null, null));
        verify(marketPriceRepository, never()).findByInstrumentIdBetween(any(), any(), any());
    }
}
