package com.noemmang.yoofinans.trading.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.noemmang.yoofinans.instruments.application.InstrumentRepository;
import com.noemmang.yoofinans.instruments.domain.Instrument;
import com.noemmang.yoofinans.instruments.domain.InstrumentType;
import com.noemmang.yoofinans.marketdata.application.MarketPriceRepository;
import com.noemmang.yoofinans.marketdata.domain.MarketPrice;
import com.noemmang.yoofinans.marketdata.domain.ValidationStatus;
import com.noemmang.yoofinans.notifications.application.NotificationService;
import com.noemmang.yoofinans.portfolio.application.PortfolioService;
import com.noemmang.yoofinans.portfolio.domain.FeeSchedule;
import com.noemmang.yoofinans.portfolio.domain.Portfolio;
import com.noemmang.yoofinans.trading.domain.FundOrder;
import com.noemmang.yoofinans.trading.domain.FundOrderStatus;
import com.noemmang.yoofinans.trading.domain.RejectionReason;
import com.noemmang.yoofinans.trading.domain.Transaction;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

// Ejecución de órdenes: espera, valor liquidativo usado, comisión de cuando se dio la orden y rechazos
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FundOrderServiceTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 3);

    @Mock FundOrderRepository orderRepository;
    @Mock TradingService tradingService;
    @Mock PortfolioService portfolioService;
    @Mock InstrumentRepository instrumentRepository;
    @Mock MarketPriceRepository marketPriceRepository;
    @Mock NotificationService notificationService;

    private FundOrderService service;

    @BeforeEach
    void setUp() {
        service = new FundOrderService(orderRepository, tradingService, portfolioService, instrumentRepository,
                marketPriceRepository, notificationService);
        // La cartera cambia sus comisiones después de dar la orden
        when(portfolioService.lockById(5L)).thenReturn(new Portfolio(5L, 1L, "Cartera", "EUR",
                new FeeSchedule(BigDecimal.TEN, BigDecimal.ZERO, BigDecimal.TEN, BigDecimal.ZERO), Instant.now()));
        when(instrumentRepository.findById(9L)).thenReturn(Optional.of(new Instrument("Fondo", "IE00B03HCZ61",
                "IE00B03HCZ61", InstrumentType.FUND, "MSCI World", "XXXX", "EUR", "Vanguard")));
        FundOrder order = FundOrder.buy(5L, 9L, new BigDecimal("100.00"), new FeeSchedule(BigDecimal.ONE,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO), Instant.parse("2026-12-03T09:00:00Z"),
                LocalTime.of(11, 0));
        when(orderRepository.findById(7L)).thenReturn(Optional.of(order));
        when(tradingService.record(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private void prices(LocalDate date, ValidationStatus status) {
        when(marketPriceRepository.findByInstrumentIdBetween(9L, DAY, DAY.plusDays(6))).thenReturn(List.of(
                new MarketPrice(9L, date, new BigDecimal("50.000000"), "EUR", "EODHD", status)));
    }

    private FundOrder savedOrder() {
        ArgumentCaptor<FundOrder> saved = ArgumentCaptor.forClass(FundOrder.class);
        verify(orderRepository).save(saved.capture());
        return saved.getValue();
    }

    @Test
    void executesAtTheFirstNetAssetValueWithTheCurrentFeeOfThePortfolio() {
        prices(DAY.plusDays(1), ValidationStatus.VALID);

        service.execute(5L, 7L);

        ArgumentCaptor<Transaction> transaction = ArgumentCaptor.forClass(Transaction.class);
        verify(tradingService).record(transaction.capture());
        assertEquals(DAY.plusDays(1), transaction.getValue().executionDate());
        assertEquals(new BigDecimal("2.000000"), transaction.getValue().shares());
        assertEquals(new BigDecimal("10.00"), transaction.getValue().fee());
        assertEquals(FundOrderStatus.EXECUTED, savedOrder().status());
    }

    @Test
    void staysPendingWhileThereIsNoNetAssetValue() {
        service.execute(5L, 7L);

        verify(orderRepository, never()).save(any());
        verify(tradingService, never()).record(any());
    }

    @Test
    void rejectsAnOrderWhoseDaysWereSkippedByTheSource() {
        when(marketPriceRepository.findLatestByInstrumentId(9L)).thenReturn(Optional.of(
                new MarketPrice(9L, DAY.plusDays(10), BigDecimal.TEN, "EUR", "EODHD", ValidationStatus.VALID)));

        service.execute(5L, 7L);

        assertEquals(RejectionReason.NO_PRICE_AVAILABLE, savedOrder().rejectionReason());
    }

    @Test
    void rejectsASuspectNetAssetValue() {
        prices(DAY, ValidationStatus.SUSPECT);

        service.execute(5L, 7L);

        assertEquals(RejectionReason.PRICE_NOT_RELIABLE, savedOrder().rejectionReason());
        verify(tradingService, never()).record(any());
    }
}
