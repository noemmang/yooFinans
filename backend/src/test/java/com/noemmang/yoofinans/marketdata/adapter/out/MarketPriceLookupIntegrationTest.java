package com.noemmang.yoofinans.marketdata.adapter.out;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.noemmang.yoofinans.IntegrationTest;
import com.noemmang.yoofinans.instruments.application.InstrumentRepository;
import com.noemmang.yoofinans.marketdata.application.MarketPriceRepository;
import com.noemmang.yoofinans.marketdata.domain.MarketPrice;
import com.noemmang.yoofinans.marketdata.domain.ValidationStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

// Búsqueda del precio de ejecución contra PostgreSQL real: último cierre, cierre de una fecha exacta y que las correcciones se vean y no los precios sustituidos
@IntegrationTest
@Transactional
class MarketPriceLookupIntegrationTest {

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

    private MarketPrice price(LocalDate date, String close, ValidationStatus status) {
        return new MarketPrice(instrumentId, date, new BigDecimal(close), "EUR", "TEST", status);
    }

    @Test
    void returnsTheLatestCloseEvenWhenInsertedOutOfOrder() {
        marketPriceRepository.saveAll(List.of(price(DAY_2, "102", ValidationStatus.VALID), price(DAY_3, "103", ValidationStatus.VALID),
                price(DAY_1, "101", ValidationStatus.VALID)));

        MarketPrice latest = marketPriceRepository.findLatestByInstrumentId(instrumentId).orElseThrow();

        assertEquals(DAY_3, latest.priceDate());
        assertEquals(0, new BigDecimal("103").compareTo(latest.closePrice()));
    }

    @Test
    void returnsNothingForAnInstrumentWithoutPrices() {
        assertTrue(marketPriceRepository.findLatestByInstrumentId(instrumentId).isEmpty());
        assertTrue(marketPriceRepository.findByInstrumentIdAndPriceDate(instrumentId, DAY_1).isEmpty());
    }

    @Test
    void returnsTheCloseOfAnExactDateAndNothingForAMissingOne() {
        marketPriceRepository.saveAll(List.of(price(DAY_1, "101", ValidationStatus.VALID), price(DAY_3, "103", ValidationStatus.SUSPECT)));

        assertEquals(0, new BigDecimal("101").compareTo(
                marketPriceRepository.findByInstrumentIdAndPriceDate(instrumentId, DAY_1).orElseThrow().closePrice()));
        assertEquals(ValidationStatus.SUSPECT,
                marketPriceRepository.findByInstrumentIdAndPriceDate(instrumentId, DAY_3).orElseThrow().validationStatus());
        assertTrue(marketPriceRepository.findByInstrumentIdAndPriceDate(instrumentId, DAY_2).isEmpty());
    }

    @Test
    void returnsTheCorrectedCloseAndNotTheSupersededOne() {
        marketPriceRepository.saveAll(List.of(price(DAY_1, "101", ValidationStatus.VALID), price(DAY_2, "102", ValidationStatus.VALID)));

        marketPriceRepository.saveCorrections(List.of(price(DAY_2, "102.50", ValidationStatus.VALID)));

        assertEquals(0, new BigDecimal("102.50").compareTo(
                marketPriceRepository.findByInstrumentIdAndPriceDate(instrumentId, DAY_2).orElseThrow().closePrice()));
        assertEquals(0, new BigDecimal("102.50").compareTo(
                marketPriceRepository.findLatestByInstrumentId(instrumentId).orElseThrow().closePrice()));
    }
}
