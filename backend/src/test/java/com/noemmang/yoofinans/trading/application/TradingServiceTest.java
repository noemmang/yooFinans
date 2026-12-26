package com.noemmang.yoofinans.trading.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.noemmang.yoofinans.instruments.application.InstrumentRepository;
import com.noemmang.yoofinans.instruments.domain.Instrument;
import com.noemmang.yoofinans.instruments.domain.InstrumentNotFoundException;
import com.noemmang.yoofinans.instruments.domain.InstrumentType;
import com.noemmang.yoofinans.marketdata.application.MarketPriceRepository;
import com.noemmang.yoofinans.marketdata.domain.MarketPrice;
import com.noemmang.yoofinans.marketdata.domain.ValidationStatus;
import com.noemmang.yoofinans.portfolio.application.PortfolioService;
import com.noemmang.yoofinans.portfolio.domain.FeeSchedule;
import com.noemmang.yoofinans.portfolio.domain.Portfolio;
import com.noemmang.yoofinans.portfolio.domain.PortfolioNotFoundException;
import com.noemmang.yoofinans.trading.domain.CurrencyMismatchException;
import com.noemmang.yoofinans.trading.domain.Holding;
import com.noemmang.yoofinans.trading.domain.InsufficientSharesException;
import com.noemmang.yoofinans.trading.domain.NoPriceAvailableException;
import com.noemmang.yoofinans.trading.domain.PriceNotReliableException;
import com.noemmang.yoofinans.trading.domain.TradeDateBeforeLastTradeException;
import com.noemmang.yoofinans.trading.domain.Transaction;
import com.noemmang.yoofinans.trading.domain.TransactionPage;
import com.noemmang.yoofinans.trading.domain.TransactionType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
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

// Reglas de compra y venta: precio de ejecución, posiciones, comisiones, orden de fechas y que un fallo no deje nada a medias
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TradingServiceTest {

    private static final Long USER_ID = 1L;
    private static final Long PORTFOLIO_ID = 5L;
    private static final Long INSTRUMENT_ID = 9L;
    private static final LocalDate DAY = LocalDate.of(2026, 12, 3);

    // Compra: 1,00 fijo y 0,25 %. Venta: 2,00 fijo y 0,50 %. Importe de partida de la cartera: 2.000,00
    private static final FeeSchedule FEES = new FeeSchedule(new BigDecimal("1"), new BigDecimal("0.25"),
            new BigDecimal("2"), new BigDecimal("0.5"));

    @Mock PortfolioService portfolioService;
    @Mock InstrumentRepository instrumentRepository;
    @Mock MarketPriceRepository marketPriceRepository;
    @Mock TransactionRepository transactionRepository;
    @Mock HoldingRepository holdingRepository;
    @Mock FundOrderRepository fundOrderRepository;

    private TradingService service;

    @BeforeEach
    void setUp() {
        service = new TradingService(portfolioService, instrumentRepository, marketPriceRepository,
                transactionRepository, holdingRepository, fundOrderRepository);
        Portfolio portfolio = new Portfolio(PORTFOLIO_ID, USER_ID, "Mi cartera", "EUR", FEES, Instant.now());
        Instrument instrument = new Instrument("iShares Core S&P 500", "IE00B5BMR087", "SXR8", InstrumentType.ETF,
                "S&P 500", "XETR", "EUR", "iShares");
        when(portfolioService.getForUpdate(USER_ID, PORTFOLIO_ID)).thenReturn(portfolio);
        when(portfolioService.getFor(USER_ID, PORTFOLIO_ID)).thenReturn(portfolio);
        when(instrumentRepository.findById(INSTRUMENT_ID)).thenReturn(Optional.of(instrument));
        when(marketPriceRepository.findLatestByInstrumentId(INSTRUMENT_ID)).thenReturn(Optional.of(price(DAY, "100.000000")));
        when(transactionRepository.findLastExecutionDate(PORTFOLIO_ID, INSTRUMENT_ID)).thenReturn(Optional.empty());
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(holdingRepository.findByPortfolioIdAndInstrumentId(PORTFOLIO_ID, INSTRUMENT_ID)).thenReturn(Optional.empty());
    }

    private static MarketPrice price(LocalDate date, String close) {
        return new MarketPrice(INSTRUMENT_ID, date, new BigDecimal(close), "EUR", "TEST", ValidationStatus.VALID);
    }

    private static Holding held(String shares) {
        return new Holding(30L, PORTFOLIO_ID, INSTRUMENT_ID, new BigDecimal(shares));
    }

    private Transaction buy(String amount) {
        return service.buy(USER_ID, PORTFOLIO_ID, INSTRUMENT_ID, new BigDecimal(amount), null);
    }

    private Transaction sell(String shares) {
        return service.sell(USER_ID, PORTFOLIO_ID, INSTRUMENT_ID, new BigDecimal(shares), null);
    }

    @Test
    void buysAtTheLatestCloseWithTheFeeOnTop() {
        Transaction transaction = buy("1000");

        assertEquals(TransactionType.BUY, transaction.type());
        assertEquals(DAY, transaction.executionDate());
        assertEquals(new BigDecimal("10.000000"), transaction.shares());
        assertEquals(new BigDecimal("3.50"), transaction.fee());
        verify(holdingRepository).save(Holding.open(PORTFOLIO_ID, INSTRUMENT_ID, new BigDecimal("10.000000")));
        verify(transactionRepository).save(any(Transaction.class));
    }

    @Test
    void addsTheBoughtSharesToAnExistingHolding() {
        when(holdingRepository.findByPortfolioIdAndInstrumentId(PORTFOLIO_ID, INSTRUMENT_ID))
                .thenReturn(Optional.of(held("5.000000")));

        buy("1000");

        ArgumentCaptor<Holding> saved = ArgumentCaptor.forClass(Holding.class);
        verify(holdingRepository).save(saved.capture());
        assertEquals(30L, saved.getValue().id());
        assertEquals(new BigDecimal("15.000000"), saved.getValue().shares());
    }

    @Test
    void buysAtTheCloseOfTheRequestedDate() {
        LocalDate earlier = DAY.minusDays(1);
        when(marketPriceRepository.findByInstrumentIdAndPriceDate(INSTRUMENT_ID, earlier))
                .thenReturn(Optional.of(price(earlier, "125.000000")));

        Transaction transaction = service.buy(USER_ID, PORTFOLIO_ID, INSTRUMENT_ID, new BigDecimal("1000"), earlier);

        assertEquals(earlier, transaction.executionDate());
        assertEquals(new BigDecimal("8.000000"), transaction.shares());
        verify(marketPriceRepository, never()).findLatestByInstrumentId(any());
    }

    @Test
    void doesNotInventAPriceForADateWithoutOne() {
        when(marketPriceRepository.findByInstrumentIdAndPriceDate(INSTRUMENT_ID, DAY.minusDays(1))).thenReturn(Optional.empty());

        assertThrows(NoPriceAvailableException.class,
                () -> service.buy(USER_ID, PORTFOLIO_ID, INSTRUMENT_ID, new BigDecimal("100"), DAY.minusDays(1)));
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void rejectsAnInstrumentWithoutAnyPrice() {
        when(marketPriceRepository.findLatestByInstrumentId(INSTRUMENT_ID)).thenReturn(Optional.empty());

        assertThrows(NoPriceAvailableException.class, () -> buy("100"));
    }

    @Test
    void rejectsASuspectPrice() {
        when(marketPriceRepository.findLatestByInstrumentId(INSTRUMENT_ID)).thenReturn(Optional.of(
                new MarketPrice(INSTRUMENT_ID, DAY, new BigDecimal("100.000000"), "EUR", "TEST", ValidationStatus.SUSPECT)));

        assertThrows(PriceNotReliableException.class, () -> buy("100"));
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void rejectsAPriceInAnotherCurrencyThanThePortfolio() {
        when(marketPriceRepository.findLatestByInstrumentId(INSTRUMENT_ID)).thenReturn(Optional.of(
                new MarketPrice(INSTRUMENT_ID, DAY, new BigDecimal("100.000000"), "USD", "TEST", ValidationStatus.VALID)));

        assertThrows(CurrencyMismatchException.class, () -> buy("100"));
    }

    @Test
    void reportsAnUnknownInstrument() {
        when(instrumentRepository.findById(INSTRUMENT_ID)).thenReturn(Optional.empty());

        assertThrows(InstrumentNotFoundException.class, () -> buy("100"));
    }

    @Test
    void buysAnyAmountBecauseThereIsNoBalance() {
        assertEquals(new BigDecimal("50000.00"), buy("50000").grossAmount());
    }

    @Test
    void rejectsASaleBeforeTheLastTradeOfTheInstrument() {
        when(transactionRepository.findLastExecutionDate(PORTFOLIO_ID, INSTRUMENT_ID))
                .thenReturn(Optional.of(DAY.plusDays(1)));

        assertThrows(TradeDateBeforeLastTradeException.class, () -> sell("1"));
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void allowsBuyingBeforeTheLastTrade() {
        when(transactionRepository.findLastExecutionDate(PORTFOLIO_ID, INSTRUMENT_ID))
                .thenReturn(Optional.of(DAY.plusDays(1)));

        assertEquals(DAY, buy("100").executionDate());
    }

    @Test
    void doesNothingElseWhenThePortfolioIsNotTheUsers() {
        when(portfolioService.getForUpdate(USER_ID, PORTFOLIO_ID)).thenThrow(new PortfolioNotFoundException(PORTFOLIO_ID));

        assertThrows(PortfolioNotFoundException.class, () -> buy("100"));
        verifyNoInteractions(instrumentRepository, marketPriceRepository, transactionRepository, holdingRepository);
    }

    @Test
    void sellsPartOfAHoldingCreditingTheAmountMinusTheFee() {
        when(holdingRepository.findByPortfolioIdAndInstrumentId(PORTFOLIO_ID, INSTRUMENT_ID))
                .thenReturn(Optional.of(held("10.000000")));
        when(marketPriceRepository.findLatestByInstrumentId(INSTRUMENT_ID)).thenReturn(Optional.of(price(DAY, "200.000000")));

        Transaction transaction = sell("4");

        assertEquals(TransactionType.SELL, transaction.type());
        assertEquals(new BigDecimal("800.00"), transaction.grossAmount());
        assertEquals(new BigDecimal("6.00"), transaction.fee());
        ArgumentCaptor<Holding> saved = ArgumentCaptor.forClass(Holding.class);
        verify(holdingRepository).save(saved.capture());
        assertEquals(new BigDecimal("6.000000"), saved.getValue().shares());
        verify(holdingRepository, never()).delete(any());
    }

    @Test
    void sellingEverythingDeletesTheHolding() {
        when(holdingRepository.findByPortfolioIdAndInstrumentId(PORTFOLIO_ID, INSTRUMENT_ID))
                .thenReturn(Optional.of(held("10.000000")));

        sell("10");

        verify(holdingRepository).delete(30L);
        verify(holdingRepository, never()).save(any());
    }

    @Test
    void rejectsSellingMoreSharesThanHeld() {
        when(holdingRepository.findByPortfolioIdAndInstrumentId(PORTFOLIO_ID, INSTRUMENT_ID))
                .thenReturn(Optional.of(held("10.000000")));

        assertThrows(InsufficientSharesException.class, () -> sell("10.000001"));
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void rejectsSellingAnInstrumentThePortfolioDoesNotHold() {
        assertThrows(InsufficientSharesException.class, () -> sell("1"));
    }

    @Test
    void listsTheTransactionsOnlyForAnOwnPortfolio() {
        Transaction transaction = Transaction.buy(PORTFOLIO_ID, INSTRUMENT_ID, DAY, new BigDecimal("100.000000"), "TEST",
                "EUR", new BigDecimal("100"), FeeSchedule.NONE);
        TransactionPage page = new TransactionPage(List.of(transaction), 0, 1, 1);
        when(transactionRepository.findPage(PORTFOLIO_ID, null, null, 0, TradingService.PAGE_SIZE)).thenReturn(page);

        assertEquals(page, service.listTransactions(USER_ID, PORTFOLIO_ID, null, null, 0));
    }

    @Test
    void treatsANegativePageAsTheFirstOne() {
        service.listTransactions(USER_ID, PORTFOLIO_ID, TransactionType.SELL, INSTRUMENT_ID, -3);

        verify(transactionRepository).findPage(PORTFOLIO_ID, TransactionType.SELL, INSTRUMENT_ID, 0, TradingService.PAGE_SIZE);
    }

    @Test
    void doesNotListTheTransactionsOrHoldingsOfAForeignPortfolio() {
        when(portfolioService.getFor(USER_ID, PORTFOLIO_ID)).thenThrow(new PortfolioNotFoundException(PORTFOLIO_ID));

        assertThrows(PortfolioNotFoundException.class, () -> service.listTransactions(USER_ID, PORTFOLIO_ID, null, null, 0));
        assertThrows(PortfolioNotFoundException.class, () -> service.listHoldings(USER_ID, PORTFOLIO_ID));
        verifyNoInteractions(transactionRepository, holdingRepository);
    }

    @Test
    void listsTheHoldingsOfAnOwnPortfolio() {
        when(holdingRepository.findAllByPortfolioId(PORTFOLIO_ID)).thenReturn(List.of(held("3.000000")));

        assertEquals(List.of(held("3.000000")), service.listHoldings(USER_ID, PORTFOLIO_ID));
    }

    @Test
    void doesNotSellSharesReservedByAPendingOrder() {
        when(holdingRepository.findByPortfolioIdAndInstrumentId(PORTFOLIO_ID, INSTRUMENT_ID)).thenReturn(Optional.of(
                new Holding(1L, PORTFOLIO_ID, INSTRUMENT_ID, new BigDecimal("5.000000"))));
        when(fundOrderRepository.findPendingSells(PORTFOLIO_ID, INSTRUMENT_ID)).thenReturn(List.of(
                com.noemmang.yoofinans.trading.domain.FundOrder.sell(PORTFOLIO_ID, INSTRUMENT_ID,
                        new BigDecimal("4.000000"), FEES, Instant.now(), java.time.LocalTime.of(11, 0))));

        assertThrows(InsufficientSharesException.class,
                () -> service.sell(USER_ID, PORTFOLIO_ID, INSTRUMENT_ID, new BigDecimal("2"), null));
    }

    @Test
    void requiresAnOrderForAFundWithoutDate() {
        when(instrumentRepository.findById(INSTRUMENT_ID)).thenReturn(Optional.of(new Instrument("Fondo",
                "IE00B03HCZ61", "IE00B03HCZ61", InstrumentType.FUND, "MSCI World", "XXXX", "EUR", "Vanguard")));

        assertThrows(com.noemmang.yoofinans.trading.domain.FundRequiresOrderException.class,
                () -> service.buy(USER_ID, PORTFOLIO_ID, INSTRUMENT_ID, new BigDecimal("100"), null));
    }
}
