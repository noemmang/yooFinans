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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

// Persistencia de precios contra PostgreSQL real: lectura, orden por fecha, correcciones que conservan el precio sustituido y restricciones de la tabla
@IntegrationTest
@Transactional
class MarketPriceRepositoryIntegrationTest {

    private static final LocalDate DAY_1 = LocalDate.of(2026, 12, 1);
    private static final LocalDate DAY_2 = LocalDate.of(2026, 12, 2);
    private static final LocalDate DAY_3 = LocalDate.of(2026, 12, 3);

    // Inserta un precio de prueba por SQL directo; falta añadir el valor de superseded_at y el paréntesis final
    private static final String INSERT_PRICE = "insert into market_prices (instrument_id, price_date, close_price, currency, source, "
            + "validation_status, superseded_at) values (?, ?, 100, 'EUR', 'TEST', 'VALID', ";

    @Autowired MarketPriceRepository marketPriceRepository;
    @Autowired InstrumentRepository instrumentRepository;
    @Autowired JdbcTemplate jdbcTemplate;

    private Long instrumentId;

    // Usa el primer instrumento del catálogo que dejan las migraciones
    @BeforeEach
    void setUp() {
        instrumentId = instrumentRepository.findAll().get(0).getId();
    }

    private MarketPrice price(Long instrument, LocalDate date, String close) {
        return new MarketPrice(instrument, date, new BigDecimal(close), "EUR", "TEST", ValidationStatus.VALID);
    }

    // Cuenta las filas de un instrumento y fecha, vigentes y sustituidas
    private int rows(LocalDate date) {
        return jdbcTemplate.queryForObject("select count(*) from market_prices where instrument_id = ? and price_date = ?",
                Integer.class, instrumentId, date);
    }

    // Cuenta solo las filas sustituidas de un instrumento y fecha
    private int supersededRows(LocalDate date) {
        return jdbcTemplate.queryForObject(
                "select count(*) from market_prices where instrument_id = ? and price_date = ? and superseded_at is not null",
                Integer.class, instrumentId, date);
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
    void aCorrectionBecomesTheCurrentCloseAndKeepsTheReplacedRow() {
        marketPriceRepository.saveAll(List.of(price(instrumentId, DAY_1, "100")));

        marketPriceRepository.saveCorrections(List.of(price(instrumentId, DAY_1, "105")));

        assertEquals(0, new BigDecimal("105").compareTo(marketPriceRepository.findClosesByInstrumentId(instrumentId).get(DAY_1)));
        assertEquals(1, marketPriceRepository.findByInstrumentIdBetween(instrumentId, DAY_1, DAY_1).size());
        assertEquals(2, rows(DAY_1));
        assertEquals(1, supersededRows(DAY_1));
    }

    @Test
    void successiveCorrectionsKeepEveryReplacedRow() {
        marketPriceRepository.saveAll(List.of(price(instrumentId, DAY_1, "100")));
        marketPriceRepository.saveCorrections(List.of(price(instrumentId, DAY_1, "105")));

        marketPriceRepository.saveCorrections(List.of(price(instrumentId, DAY_1, "107")));

        assertEquals(0, new BigDecimal("107").compareTo(marketPriceRepository.findClosesByInstrumentId(instrumentId).get(DAY_1)));
        assertEquals(3, rows(DAY_1));
        assertEquals(2, supersededRows(DAY_1));
    }

    @Test
    void aCorrectionDoesNotTouchOtherDates() {
        marketPriceRepository.saveAll(List.of(price(instrumentId, DAY_1, "100"), price(instrumentId, DAY_2, "101")));

        marketPriceRepository.saveCorrections(List.of(price(instrumentId, DAY_1, "105")));

        assertEquals(1, rows(DAY_2));
        assertEquals(0, supersededRows(DAY_2));
        assertEquals(0, new BigDecimal("101").compareTo(marketPriceRepository.findClosesByInstrumentId(instrumentId).get(DAY_2)));
    }

    @Test
    void allowsSeveralReplacedRowsButOnlyOneCurrentRowPerDateAndSourceInDatabase() {
        jdbcTemplate.update(INSERT_PRICE + "now())", instrumentId, DAY_1);
        jdbcTemplate.update(INSERT_PRICE + "now())", instrumentId, DAY_1);
        jdbcTemplate.update(INSERT_PRICE + "null)", instrumentId, DAY_1);

        assertThrows(DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(INSERT_PRICE + "null)", instrumentId, DAY_1));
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