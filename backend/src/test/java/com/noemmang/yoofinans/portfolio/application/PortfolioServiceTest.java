package com.noemmang.yoofinans.portfolio.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.noemmang.yoofinans.portfolio.domain.FeeSchedule;
import com.noemmang.yoofinans.portfolio.domain.Portfolio;
import com.noemmang.yoofinans.portfolio.domain.PortfolioLimitReachedException;
import com.noemmang.yoofinans.portfolio.domain.PortfolioNameAlreadyUsedException;
import com.noemmang.yoofinans.portfolio.domain.PortfolioNotFoundException;
import java.math.BigDecimal;
import java.time.Instant;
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

// Reglas de los casos de uso de carteras: límite por usuario, nombre único normalizado, acceso solo a las propias, bloqueo para operar y cambio de comisiones
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PortfolioServiceTest {

    private static final Long USER_ID = 1L;

    @Mock PortfolioRepository portfolioRepository;
    @Mock PastTradeFees pastTradeFees;

    private PortfolioService service;

    @BeforeEach
    void setUp() {
        service = new PortfolioService(portfolioRepository, pastTradeFees);
    }

    @Test
    void createsThePortfolioWithTrimmedName() {
        when(portfolioRepository.countByUserId(USER_ID)).thenReturn(0L);
        when(portfolioRepository.existsByUserIdAndName(USER_ID, "Mi cartera")).thenReturn(false);
        when(portfolioRepository.save(any(Portfolio.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.create(USER_ID, "  Mi cartera ");

        ArgumentCaptor<Portfolio> saved = ArgumentCaptor.forClass(Portfolio.class);
        verify(portfolioRepository).save(saved.capture());
        assertEquals("Mi cartera", saved.getValue().name());
        assertEquals(USER_ID, saved.getValue().userId());
    }

    @Test
    void rejectsCreationWhenTheUserReachedTheLimit() {
        when(portfolioRepository.countByUserId(USER_ID)).thenReturn((long) PortfolioService.MAX_PORTFOLIOS_PER_USER);

        assertThrows(PortfolioLimitReachedException.class,
                () -> service.create(USER_ID, "Otra"));
        verify(portfolioRepository, never()).save(any());
    }

    @Test
    void rejectsADuplicateNameComparedAfterTrimming() {
        when(portfolioRepository.countByUserId(USER_ID)).thenReturn(1L);
        when(portfolioRepository.existsByUserIdAndName(USER_ID, "Mi cartera")).thenReturn(true);

        assertThrows(PortfolioNameAlreadyUsedException.class,
                () -> service.create(USER_ID, " Mi cartera "));
        verify(portfolioRepository, never()).save(any());
    }

    @Test
    void returnsAPortfolioOfTheUser() {
        Portfolio portfolio = new Portfolio(5L, USER_ID, "Mi cartera", "EUR", FeeSchedule.NONE, Instant.now());
        when(portfolioRepository.findByIdAndUserId(5L, USER_ID)).thenReturn(Optional.of(portfolio));

        assertEquals(portfolio, service.getFor(USER_ID, 5L));
    }

    @Test
    void reportsNotFoundWhenThePortfolioIsMissingOrBelongsToAnotherUser() {
        when(portfolioRepository.findByIdAndUserId(5L, USER_ID)).thenReturn(Optional.empty());

        assertThrows(PortfolioNotFoundException.class, () -> service.getFor(USER_ID, 5L));
    }

    @Test
    void listsThePortfoliosOfTheUser() {
        Portfolio portfolio = new Portfolio(5L, USER_ID, "Mi cartera", "EUR", FeeSchedule.NONE, Instant.now());
        when(portfolioRepository.findAllByUserId(USER_ID)).thenReturn(List.of(portfolio));

        assertEquals(List.of(portfolio), service.listFor(USER_ID));
    }

    @Test
    void locksAPortfolioOfTheUserForUpdate() {
        Portfolio portfolio = new Portfolio(5L, USER_ID, "Mi cartera", "EUR", FeeSchedule.NONE, Instant.now());
        when(portfolioRepository.findByIdAndUserIdForUpdate(5L, USER_ID)).thenReturn(Optional.of(portfolio));

        assertEquals(portfolio, service.getForUpdate(USER_ID, 5L));
    }

    @Test
    void reportsNotFoundWhenLockingAMissingOrForeignPortfolio() {
        when(portfolioRepository.findByIdAndUserIdForUpdate(5L, USER_ID)).thenReturn(Optional.empty());

        assertThrows(PortfolioNotFoundException.class, () -> service.getForUpdate(USER_ID, 5L));
    }

    @Test
    void updatesTheFeesOfAnOwnPortfolioAndReturnsItWithThem() {
        Portfolio portfolio = new Portfolio(5L, USER_ID, "Mi cartera", "EUR", FeeSchedule.NONE, Instant.now());
        FeeSchedule fees = new FeeSchedule(BigDecimal.ONE, new BigDecimal("0.25"), BigDecimal.ONE, BigDecimal.ZERO);
        when(portfolioRepository.findByIdAndUserIdForUpdate(5L, USER_ID)).thenReturn(Optional.of(portfolio));

        Portfolio updated = service.updateFees(USER_ID, 5L, fees);

        verify(portfolioRepository).updateFees(5L, fees);
        verify(pastTradeFees).recalculate(5L, fees);
        assertEquals(fees, updated.fees());
    }

    @Test
    void doesNotUpdateTheFeesOfAForeignPortfolio() {
        when(portfolioRepository.findByIdAndUserIdForUpdate(5L, USER_ID)).thenReturn(Optional.empty());

        assertThrows(PortfolioNotFoundException.class, () -> service.updateFees(USER_ID, 5L, FeeSchedule.NONE));
        verify(portfolioRepository, never()).updateFees(any(), any());
    }

    @Test
    void deletesAnOwnPortfolio() {
        Portfolio portfolio = new Portfolio(5L, USER_ID, "Mi cartera", "EUR", FeeSchedule.NONE, Instant.now());
        when(portfolioRepository.findByIdAndUserIdForUpdate(5L, USER_ID)).thenReturn(Optional.of(portfolio));

        service.delete(USER_ID, 5L);

        verify(portfolioRepository).delete(5L);
    }

    @Test
    void doesNotDeleteAForeignPortfolio() {
        when(portfolioRepository.findByIdAndUserIdForUpdate(5L, USER_ID)).thenReturn(Optional.empty());

        assertThrows(PortfolioNotFoundException.class, () -> service.delete(USER_ID, 5L));
        verify(portfolioRepository, never()).delete(any());
    }

    @Test
    void renamesAnOwnPortfolioWithTheTrimmedName() {
        Portfolio portfolio = new Portfolio(5L, USER_ID, "Mi cartera", "EUR", FeeSchedule.NONE, Instant.now());
        when(portfolioRepository.findByIdAndUserIdForUpdate(5L, USER_ID)).thenReturn(Optional.of(portfolio));

        Portfolio renamed = service.rename(USER_ID, 5L, "  Jubilación ");

        verify(portfolioRepository).rename(5L, "Jubilación");
        assertEquals("Jubilación", renamed.name());
    }

    @Test
    void allowsChangingOnlyTheCaseOfTheName() {
        Portfolio portfolio = new Portfolio(5L, USER_ID, "Mi cartera", "EUR", FeeSchedule.NONE, Instant.now());
        when(portfolioRepository.findByIdAndUserIdForUpdate(5L, USER_ID)).thenReturn(Optional.of(portfolio));
        when(portfolioRepository.existsByUserIdAndName(USER_ID, "Mi Cartera")).thenReturn(true);

        service.rename(USER_ID, 5L, "Mi Cartera");

        verify(portfolioRepository).rename(5L, "Mi Cartera");
    }

    @Test
    void doesNotRenameToTheNameOfAnotherPortfolio() {
        Portfolio portfolio = new Portfolio(5L, USER_ID, "Mi cartera", "EUR", FeeSchedule.NONE, Instant.now());
        when(portfolioRepository.findByIdAndUserIdForUpdate(5L, USER_ID)).thenReturn(Optional.of(portfolio));
        when(portfolioRepository.existsByUserIdAndName(USER_ID, "Otra")).thenReturn(true);

        assertThrows(PortfolioNameAlreadyUsedException.class, () -> service.rename(USER_ID, 5L, "Otra"));
        verify(portfolioRepository, never()).rename(any(), any());
    }

    @Test
    void doesNotRenameAForeignPortfolio() {
        when(portfolioRepository.findByIdAndUserIdForUpdate(5L, USER_ID)).thenReturn(Optional.empty());

        assertThrows(PortfolioNotFoundException.class, () -> service.rename(USER_ID, 5L, "Otra"));
        verify(portfolioRepository, never()).rename(any(), any());
    }
}
