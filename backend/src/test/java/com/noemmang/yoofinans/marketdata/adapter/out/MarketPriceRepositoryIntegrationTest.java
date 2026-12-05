package com.noemmang.yoofinans.marketdata.adapter.out;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.noemmang.yoofinans.IntegrationTest;
import com.noemmang.yoofinans.instruments.application.InstrumentRepository;
import com.noemmang.yoofinans.marketdata.application.MarketPriceRepository;
import com.noemmang.yoofinans.marketdata.domain.MarketPrice;
import com.noemmang.yoofinans.marketdata.domain.ValidationStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

// Persistencia de precios contra PostgreSQL real: lectura, orden por fecha y restricciones de la tabla
@IntegrationTest
@Transactional
class MarketPriceRepositoryIntegrationTest {

    private static final LocalDate DAY_1 = LocalDate.of(2026, 12, 1);
    private static final LocalDate DAY_2 = LocalDate.of(2026, 12, 2);
    private static final LocalDate DAY_3 = LocalDate.of(2026, 12, 3);

    @Autowired MarketPriceRepository marketPriceRepository;
    @Autowired InstrumentRepository instrumentRepository;

    private Long instrumentId;

    // Usa el primer instrumento del catálogo que dejan las migraciones
    @BeforeEach
    void setUp() {
        instrumentId = instrumentRepository.findAll().get(0).getId();
    }

    private MarketPrice price(Long instrument, LocalDate date, String close) {
        return new MarketPrice(instrument, date, new BigDecimal(close), "EUR", "TEST", ValidationStatus.VALID);
    }

    @Test
    void readsBackStoredClosesByDate() {
        marketPriceRepository.saveAll(List.of(price(instrumentId, DAY_1, "100.50"), price(instrumentId, DAY_2, "101.25")));

        Map<LocalDate, BigDecimal> closes = marketPriceRepository.findClosesByInstrumentId(instrumentId);

        assertEquals(2, closes.size());
        assertEquals(0, new BigDecimal("100.50").compareTo(closes.get(DAY_1)));
        assertEquals(0, new BigDecimal("101.25").compareTo(closes.get(DAY_2)));
    }

    @Test
    void returnsRangeOrderedByDate() {
        marketPriceRepository.saveAll(List.of(price(instrumentId, DAY_3, "103"), price(instrumentId, DAY_1, "101"),
                price(instrumentId, DAY_2, "102")));

        List<MarketPrice> range = marketPriceRepository.findByInstrumentIdBetween(instrumentId, DAY_1, DAY_2);

        assertEquals(List.of(DAY_1, DAY_2), range.stream().map(MarketPrice::priceDate).toList());
    }

    @Test
    void rejectsSecondPriceForSameDateAndSource() {
        marketPriceRepository.saveAll(List.of(price(instrumentId, DAY_1, "100")));

        assertThrows(DataIntegrityViolationException.class,
                () -> marketPriceRepository.saveAll(List.of(price(instrumentId, DAY_1, "105"))));
    }

    @Test
    void rejectsNonPositivePrice() {
        assertThrows(DataIntegrityViolationException.class,
                () -> marketPriceRepository.saveAll(List.of(price(instrumentId, DAY_1, "0"))));
    }

    @Test
    void rejectsPriceOfUnknownInstrument() {
        assertThrows(DataIntegrityViolationException.class,
                () -> marketPriceRepository.saveAll(List.of(price(999_999L, DAY_1, "100"))));
    }
}