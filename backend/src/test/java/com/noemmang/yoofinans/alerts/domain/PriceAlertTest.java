package com.noemmang.yoofinans.alerts.domain;

import com.noemmang.yoofinans.alerts.domain.AlertDirection;
import com.noemmang.yoofinans.alerts.domain.PriceAlert;
import com.noemmang.yoofinans.marketdata.domain.MarketPrice;
import com.noemmang.yoofinans.marketdata.domain.ValidationStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Cuándo salta una alerta: sentido, igualdad, fecha de inicio y precios sospechosos
class PriceAlertTest {

    private static PriceAlert alert(AlertDirection direction) {
        return PriceAlert.watch(1L, 2L, direction, new BigDecimal("100"), LocalDate.of(2026, 12, 2));
    }

    private static MarketPrice price(String date, String close, ValidationStatus status) {
        return new MarketPrice(2L, LocalDate.parse(date), new BigDecimal(close), "EUR", "TEST", status);
    }

    private static MarketPrice price(String date, String close) {
        return price(date, close, ValidationStatus.VALID);
    }

    @Test
    void triggersAtTheFirstCloseThatReachesTheTarget() {
        List<MarketPrice> prices = List.of(price("2026-12-02", "99"), price("2026-12-03", "100.000000"),
                price("2026-12-04", "120"));

        assertEquals(price("2026-12-03", "100.000000"), alert(AlertDirection.ABOVE).firstMatch(prices).orElseThrow());
        assertEquals(price("2026-12-02", "99"), alert(AlertDirection.BELOW).firstMatch(prices).orElseThrow());
    }

    @Test
    void ignoresOlderAndSuspectPrices() {
        List<MarketPrice> prices = List.of(price("2026-12-01", "150"),
                price("2026-12-03", "150", ValidationStatus.SUSPECT), price("2026-12-04", "90"));

        assertTrue(alert(AlertDirection.ABOVE).firstMatch(prices).isEmpty());
    }
}
