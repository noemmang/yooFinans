package com.noemmang.yoofinans.instruments.adapter.out;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.noemmang.yoofinans.IntegrationTest;
import com.noemmang.yoofinans.instruments.domain.Instrument;
import com.noemmang.yoofinans.instruments.domain.InstrumentType;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

// Catálogo contra PostgreSQL real: datos de las migraciones V2, V20 y V21 y restricciones de unicidad y formato de ISIN
@IntegrationTest
@Transactional
class InstrumentCatalogIntegrationTest {

    @Autowired SpringDataInstrumentRepository repository;

    @Test
    void initialCatalogHasSixEtfsInXetraAndTwoUnlistedFunds() {
        List<Instrument> instruments = repository.findAll();

        assertEquals(Set.of("SXR8", "EUNL", "VAGF", "CEMD", "CEMK", "IS3N", "IE00B03HCZ61", "IE0032126645"),
                instruments.stream().map(Instrument::getTicker).collect(Collectors.toSet()));
        for (Instrument instrument : instruments) {
            boolean fund = instrument.getInstrumentType() == InstrumentType.FUND;
            assertEquals(fund ? "XXXX" : "XETR", instrument.getExchangeMic());
            assertEquals("EUR", instrument.getCurrency());
        }
    }

    @Test
    void rejectsSameIsinInSameExchange() {
        Instrument duplicate = new Instrument("Duplicate", "IE00B5BMR087", "DUP1", InstrumentType.ETF, null, "XETR", "EUR",
                "iShares");

        assertThrows(DataIntegrityViolationException.class, () -> repository.save(duplicate));
    }

    @Test
    void rejectsIsinWithInvalidFormat() {
        Instrument invalid = new Instrument("Invalid", "123456789012", "BAD1", InstrumentType.ETF, null, "XETR", "EUR",
                "Test");

        assertThrows(DataIntegrityViolationException.class, () -> repository.save(invalid));
    }
}