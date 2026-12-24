package com.noemmang.yoofinans.alerts.application;

import com.noemmang.yoofinans.alerts.domain.AlertDirection;
import com.noemmang.yoofinans.alerts.domain.AlertLimitReachedException;
import com.noemmang.yoofinans.alerts.domain.AlertNotFoundException;
import com.noemmang.yoofinans.alerts.domain.PriceAlert;
import com.noemmang.yoofinans.instruments.application.InstrumentRepository;
import com.noemmang.yoofinans.instruments.domain.InstrumentNotFoundException;
import com.noemmang.yoofinans.marketdata.application.MarketPriceRepository;
import com.noemmang.yoofinans.marketdata.domain.MarketPrice;
import com.noemmang.yoofinans.trading.domain.NoPriceAvailableException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Casos de uso de las alertas de precio; el usuario sale siempre del token
@Service
@Transactional
public class AlertService {

    public static final int MAX_ALERTS_PER_USER = 20;
    private static final LocalDate LAST_DATE = LocalDate.of(9999, 12, 31);

    private final AlertRepository alerts;
    private final InstrumentRepository instruments;
    private final MarketPriceRepository prices;

    public AlertService(AlertRepository alerts, InstrumentRepository instruments, MarketPriceRepository prices) {
        this.alerts = alerts;
        this.instruments = instruments;
        this.prices = prices;
    }

    // Crea la alerta vigilando desde el último cierre guardado; si ese cierre ya cumple el objetivo, nace saltada
    // Lanza InstrumentNotFound, NoPriceAvailable o AlertLimitReached
    public PriceAlert create(Long userId, Long instrumentId, AlertDirection direction, BigDecimal targetPrice) {
        instruments.findById(instrumentId).orElseThrow(() -> new InstrumentNotFoundException(instrumentId));
        MarketPrice latest = prices.findLatestByInstrumentId(instrumentId)
                .orElseThrow(NoPriceAvailableException::new);
        if (alerts.countByUserId(userId) >= MAX_ALERTS_PER_USER) {
            throw new AlertLimitReachedException();
        }
        PriceAlert alert = PriceAlert.watch(userId, instrumentId, direction, targetPrice, latest.priceDate());
        return alerts.save(alert.firstMatch(List.of(latest)).map(alert::triggeredBy).orElse(alert));
    }

    @Transactional(readOnly = true)
    public List<PriceAlert> list(Long userId) {
        return alerts.findAllByUserId(userId);
    }

    public void delete(Long userId, Long alertId) {
        if (!alerts.delete(userId, alertId)) {
            throw new AlertNotFoundException();
        }
    }

    @Transactional(readOnly = true)
    public int unseenCount(Long userId) {
        return alerts.countUnseen(userId);
    }

    public void markSeen(Long userId) {
        alerts.markSeen(userId);
    }

    // Revisa las alertas pendientes con todos los cierres desde que se crearon, así un día sin Job no pierde avisos
    // Devuelve cuántas han saltado
    public int checkPending() {
        int triggered = 0;
        for (PriceAlert alert : alerts.findPending()) {
            var match = alert.firstMatch(
                    prices.findByInstrumentIdBetween(alert.instrumentId(), alert.watchFrom(), LAST_DATE));
            if (match.isPresent()
                    && alerts.trigger(alert.id(), match.get().priceDate(), match.get().closePrice())) {
                triggered++;
            }
        }
        return triggered;
    }
}
