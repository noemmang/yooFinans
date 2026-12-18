package com.noemmang.yoofinans.identity.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.noemmang.yoofinans.identity.domain.InvalidRefreshTokenException;
import com.noemmang.yoofinans.identity.domain.RefreshToken;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

// Reglas de los refresh tokens: solo se guarda el hash, rotación, caducidad y revocación de la sesión ante reutilización
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RefreshTokenServiceTest {

    private static final Duration LIFETIME = Duration.ofDays(14);
    private static final Long USER_ID = 7L;
    private static final Long TOKEN_ID = 1L;

    @Mock RefreshTokenRepository refreshTokenRepository;

    private RefreshTokenService service;

    @BeforeEach
    void setUp() {
        service = new RefreshTokenService(refreshTokenRepository, new RefreshTokenPolicy(LIFETIME));
    }

    // Token guardado con el hash del valor en claro dado
    private static RefreshToken storedToken(String rawToken, Instant expiresAt, Instant revokedAt) {
        return new RefreshToken(TOKEN_ID, USER_ID, RefreshTokenService.hash(rawToken), expiresAt, revokedAt,
                Instant.now());
    }

    @Test
    void storesOnlyTheHashAndTheExpiryOfTheIssuedToken() {
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        String rawToken = service.issueFor(USER_ID);

        ArgumentCaptor<RefreshToken> saved = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(saved.capture());
        assertEquals(USER_ID, saved.getValue().userId());
        assertEquals(RefreshTokenService.hash(rawToken), saved.getValue().tokenHash());
        assertNotEquals(rawToken, saved.getValue().tokenHash());
        assertTrue(saved.getValue().tokenHash().matches("[0-9a-f]{64}"));
        assertTrue(saved.getValue().expiresAt().isAfter(Instant.now().plus(LIFETIME).minusSeconds(60)));
        assertTrue(saved.getValue().expiresAt().isBefore(Instant.now().plus(LIFETIME).plusSeconds(60)));
    }

    @Test
    void issuesADifferentTokenEveryTime() {
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertNotEquals(service.issueFor(USER_ID), service.issueFor(USER_ID));
    }

    @Test
    void consumeRevokesTheTokenAndReturnsItsUser() {
        RefreshToken token = storedToken("raw", Instant.now().plusSeconds(3600), null);
        when(refreshTokenRepository.findByTokenHash(RefreshTokenService.hash("raw"))).thenReturn(Optional.of(token));
        when(refreshTokenRepository.revokeIfActive(eq(TOKEN_ID), any(Instant.class))).thenReturn(true);

        assertEquals(USER_ID, service.consume("raw"));
        verify(refreshTokenRepository).revokeIfActive(eq(TOKEN_ID), any(Instant.class));
    }

    @Test
    void rejectsUnknownToken() {
        when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.empty());

        assertThrows(InvalidRefreshTokenException.class, () -> service.consume("unknown"));
        verify(refreshTokenRepository, never()).revokeIfActive(any(), any());
    }

    @Test
    void rejectsExpiredTokenWithoutRevokingAnything() {
        RefreshToken token = storedToken("raw", Instant.now().minusSeconds(1), null);
        when(refreshTokenRepository.findByTokenHash(RefreshTokenService.hash("raw"))).thenReturn(Optional.of(token));

        assertThrows(InvalidRefreshTokenException.class, () -> service.consume("raw"));
        verify(refreshTokenRepository, never()).revokeIfActive(any(), any());
        verify(refreshTokenRepository, never()).revokeAllActiveByUserId(any(), any());
    }

    @Test
    void revokesAllTokensOfTheUserWhenARevokedTokenIsReused() {
        RefreshToken token = storedToken("raw", Instant.now().plusSeconds(3600), Instant.now().minusSeconds(10));
        when(refreshTokenRepository.findByTokenHash(RefreshTokenService.hash("raw"))).thenReturn(Optional.of(token));

        assertThrows(InvalidRefreshTokenException.class, () -> service.consume("raw"));
        verify(refreshTokenRepository).revokeAllActiveByUserId(eq(USER_ID), any(Instant.class));
    }

    @Test
    void revokesAllTokensWhenAnotherRequestSpentTheTokenAtTheSameTime() {
        RefreshToken token = storedToken("raw", Instant.now().plusSeconds(3600), null);
        when(refreshTokenRepository.findByTokenHash(RefreshTokenService.hash("raw"))).thenReturn(Optional.of(token));
        when(refreshTokenRepository.revokeIfActive(eq(TOKEN_ID), any(Instant.class))).thenReturn(false);

        assertThrows(InvalidRefreshTokenException.class, () -> service.consume("raw"));
        verify(refreshTokenRepository).revokeAllActiveByUserId(eq(USER_ID), any(Instant.class));
    }

    @Test
    void revokeMarksAKnownTokenAsRevoked() {
        RefreshToken token = storedToken("raw", Instant.now().plusSeconds(3600), null);
        when(refreshTokenRepository.findByTokenHash(RefreshTokenService.hash("raw"))).thenReturn(Optional.of(token));

        service.revoke("raw");

        verify(refreshTokenRepository).revokeIfActive(eq(TOKEN_ID), any(Instant.class));
    }

    @Test
    void revokeIgnoresAnUnknownToken() {
        when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.empty());

        service.revoke("unknown");

        verify(refreshTokenRepository, never()).revokeIfActive(any(), any());
    }
}