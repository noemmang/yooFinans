package com.noemmang.yoofinans.marketdata.application;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import com.noemmang.yoofinans.instruments.application.InstrumentRepository;
import com.noemmang.yoofinans.instruments.domain.InstrumentNotFoundException;
import com.noemmang.yoofinans.marketdata.domain.InvalidComparisonException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

// Comparación: solo 2 o 3 instrumentos distintos y existentes
@ExtendWith(MockitoExtension.class)
class PriceComparisonServiceTest {

    @Mock InstrumentRepository instrumentRepository;
    @Mock MarketPriceRepository marketPriceRepository;

    private PriceComparisonService service() {
        return new PriceComparisonService(instrumentRepository, marketPriceRepository);
    }

    @Test
    void rejectsOneFourOrRepeatedInstruments() {
        for (List<Long> ids : List.of(List.of(1L), List.of(1L, 2L, 3L, 4L), List.of(1L, 1L))) {
            assertThrows(InvalidComparisonException.class, () -> service().compare(ids));
        }
    }

    @Test
    void throwsNotFoundForAnUnknownInstrument() {
        when(instrumentRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(InstrumentNotFoundException.class, () -> service().compare(List.of(1L, 2L)));
    }
}
