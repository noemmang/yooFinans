package com.noemmang.yoofinans.analytics.application;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.noemmang.yoofinans.instruments.application.InstrumentRepository;
import com.noemmang.yoofinans.marketdata.application.MarketPriceRepository;
import com.noemmang.yoofinans.portfolio.application.PortfolioService;
import com.noemmang.yoofinans.portfolio.domain.PortfolioNotFoundException;
import com.noemmang.yoofinans.trading.application.TransactionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

// Acceso por usuario: una cartera ajena no llega a leer historial ni precios
@ExtendWith(MockitoExtension.class)
class AnalyticsServiceTest {

    @Mock PortfolioService portfolioService;
    @Mock TransactionRepository transactionRepository;
    @Mock InstrumentRepository instrumentRepository;
    @Mock MarketPriceRepository marketPriceRepository;
    @InjectMocks AnalyticsService analyticsService;

    @Test
    void readsNothingForAPortfolioOfAnotherUser() {
        when(portfolioService.getFor(1L, 2L)).thenThrow(PortfolioNotFoundException.class);

        assertThrows(PortfolioNotFoundException.class, () -> analyticsService.summary(1L, 2L));

        verifyNoInteractions(transactionRepository, instrumentRepository, marketPriceRepository);
    }
}
