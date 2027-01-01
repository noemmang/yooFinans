package com.noemmang.yoofinans.trading.application;

import com.noemmang.yoofinans.instruments.domain.Instrument;
import com.noemmang.yoofinans.marketdata.application.PriceCorrectionListener;
import com.noemmang.yoofinans.notifications.application.NotificationService;
import com.noemmang.yoofinans.notifications.domain.Notification;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Avisa de una corrección de precios a quien tiene ahora participaciones del instrumento
@Service
public class PriceCorrectionNotifier implements PriceCorrectionListener {

    private final HoldingRepository holdingRepository;
    private final NotificationService notificationService;

    public PriceCorrectionNotifier(HoldingRepository holdingRepository, NotificationService notificationService) {
        this.holdingRepository = holdingRepository;
        this.notificationService = notificationService;
    }

    // Un aviso por usuario, aunque tenga el instrumento en varias carteras
    @Override
    @Transactional
    public void pricesCorrected(Instrument instrument, LocalDate date, BigDecimal previousPrice, BigDecimal price,
                                int sessions) {
        holdingRepository.findUserIdsByInstrumentId(instrument.getId()).forEach(userId ->
                notificationService.publish(Notification.priceCorrected(userId, instrument.getTicker(), date,
                        previousPrice, price, sessions)));
    }
}
