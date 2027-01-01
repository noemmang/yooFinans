package com.noemmang.yoofinans.marketdata.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.noemmang.yoofinans.instruments.application.InstrumentRepository;
import com.noemmang.yoofinans.instruments.domain.Instrument;
import com.noemmang.yoofinans.marketdata.domain.MarketPrice;
import com.noemmang.yoofinans.marketdata.domain.ValidationStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

// Listado de mercado: rango pedido al puerto e instrumentos sin precios
@ExtendWith(MockitoExtension.class)
class MarketOverviewServiceTest {

    @Mock InstrumentRepository instrumentRepository;
    @Mock MarketPriceRepository marketPriceRepository;

    @Test
    void returnsEveryInstrumentAndLeavesTrendEmptyWithoutPrices() {
        Instrument priced = mock(Instrument.class);
        Instrument empty = mock(Instrument.class);
        when(priced.getId()).thenReturn(1L);
        when(empty.getId()).thenReturn(2L);
        MarketPrice latest = new MarketPrice(1L, LocalDate.of(2026, 12, 23), new BigDecimal("10"), "EUR", "TEST",
                ValidationStatus.VALID);
        when(instrumentRepository.findAll()).thenReturn(List.of(priced, empty));
        when(marketPriceRepository.findLatestByInstrumentId(1L)).thenReturn(Optional.of(latest));
        when(marketPriceRepository.findLatestByInstrumentId(2L)).thenReturn(Optional.empty());
        when(marketPriceRepository.findByInstrumentIdBetween(1L, LocalDate.of(2025, 12, 9), latest.priceDate()))
                .thenReturn(List.of(latest));

        List<MarketOverviewService.Quote> quotes =
                new MarketOverviewService(instrumentRepository, marketPriceRepository).overview();

        assertEquals(2, quotes.size());
        assertEquals(new BigDecimal("10"), quotes.get(0).trend().closePrice());
        assertNull(quotes.get(1).trend());
    }
}
