package com.noemmang.yoofinans.identity.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.noemmang.yoofinans.identity.domain.EmailAlreadyRegisteredException;
import com.noemmang.yoofinans.identity.domain.InvalidCredentialsException;
import com.noemmang.yoofinans.identity.domain.InvalidRefreshTokenException;
import com.noemmang.yoofinans.identity.domain.PasswordTooLongException;
import com.noemmang.yoofinans.identity.domain.User;
import com.noemmang.yoofinans.notifications.application.NotificationService;
import com.noemmang.yoofinans.notifications.domain.Notification;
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

// Reglas de registro, login, renovación y cierre de sesión: correo normalizado, contraseña solo hasheada, límite de 72 bytes y errores sin distinguir causa
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthenticationServiceTest {

    private static final String PASSWORD = "secret-pass";
    // 37 caracteres de 2 bytes cada uno: 74 bytes, por encima del límite aunque tenga menos de 72 caracteres
    private static final String TOO_LONG_IN_BYTES = "ñ".repeat(37);

    @Mock UserRepository userRepository;
    @Mock PasswordHasher passwordHasher;
    @Mock AccessTokenIssuer accessTokenIssuer;
    @Mock RefreshTokenService refreshTokenService;
    @Mock NotificationService notificationService;

    private AuthenticationService service;

    @BeforeEach
    void setUp() {
        service = new AuthenticationService(userRepository, passwordHasher, accessTokenIssuer, refreshTokenService,
                notificationService);
    }

    @Test
    void storesNormalizedEmailAndHashedPassword() {
        when(userRepository.existsByEmail("ana@example.com")).thenReturn(false);
        when(passwordHasher.hash(PASSWORD)).thenReturn("HASHED");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.register("  Ana@Example.COM ", PASSWORD);

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertEquals("ana@example.com", saved.getValue().email());
        assertEquals("HASHED", saved.getValue().passwordHash());
        verify(notificationService).publish(any(Notification.class));
    }

    @Test
    void rejectsAlreadyRegisteredEmail() {
        when(userRepository.existsByEmail("ana@example.com")).thenReturn(true);

        assertThrows(EmailAlreadyRegisteredException.class, () -> service.register("ANA@example.com", PASSWORD));
        verify(userRepository, never()).save(any());
    }

    @Test
    void rejectsPasswordLongerThan72BytesOnRegister() {
        assertThrows(PasswordTooLongException.class, () -> service.register("ana@example.com", TOO_LONG_IN_BYTES));
        verify(passwordHasher, never()).hash(any());
    }

    @Test
    void issuesAccessAndRefreshTokensForValidCredentials() {
        User user = new User(1L, "ana@example.com", "HASHED", Instant.now());
        AccessToken accessToken = new AccessToken("jwt", 900);
        when(userRepository.findByEmail("ana@example.com")).thenReturn(Optional.of(user));
        when(passwordHasher.matches(PASSWORD, "HASHED")).thenReturn(true);
        when(accessTokenIssuer.issue(user)).thenReturn(accessToken);
        when(refreshTokenService.issueFor(1L)).thenReturn("refresh-raw");

        AuthTokens tokens = service.login(" Ana@Example.com", PASSWORD);

        assertSame(accessToken, tokens.accessToken());
        assertEquals("refresh-raw", tokens.refreshToken());
    }

    @Test
    void rejectsUnknownEmailOnLogin() {
        when(userRepository.findByEmail("ana@example.com")).thenReturn(Optional.empty());

        assertThrows(InvalidCredentialsException.class, () -> service.login("ana@example.com", PASSWORD));
        verify(accessTokenIssuer, never()).issue(any());
        verify(refreshTokenService, never()).issueFor(any());
    }

    @Test
    void rejectsWrongPasswordOnLogin() {
        User user = new User(1L, "ana@example.com", "HASHED", Instant.now());
        when(userRepository.findByEmail("ana@example.com")).thenReturn(Optional.of(user));
        when(passwordHasher.matches("other-pass", "HASHED")).thenReturn(false);

        assertThrows(InvalidCredentialsException.class, () -> service.login("ana@example.com", "other-pass"));
        verify(accessTokenIssuer, never()).issue(any());
        verify(refreshTokenService, never()).issueFor(any());
    }

    @Test
    void rejectsPasswordLongerThan72BytesOnLoginWithoutHashing() {
        User user = new User(1L, "ana@example.com", "HASHED", Instant.now());
        when(userRepository.findByEmail("ana@example.com")).thenReturn(Optional.of(user));

        assertThrows(InvalidCredentialsException.class, () -> service.login("ana@example.com", TOO_LONG_IN_BYTES));
        verify(passwordHasher, never()).matches(any(), any());
    }

    @Test
    void refreshSpendsTheOldTokenAndIssuesANewPair() {
        User user = new User(1L, "ana@example.com", "HASHED", Instant.now());
        AccessToken accessToken = new AccessToken("jwt", 900);
        when(refreshTokenService.consume("old-raw")).thenReturn(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(accessTokenIssuer.issue(user)).thenReturn(accessToken);
        when(refreshTokenService.issueFor(1L)).thenReturn("new-raw");

        AuthTokens tokens = service.refresh("old-raw");

        assertSame(accessToken, tokens.accessToken());
        assertEquals("new-raw", tokens.refreshToken());
    }

    @Test
    void refreshIssuesNothingWhenTheTokenIsInvalid() {
        when(refreshTokenService.consume("bad-raw")).thenThrow(new InvalidRefreshTokenException());

        assertThrows(InvalidRefreshTokenException.class, () -> service.refresh("bad-raw"));
        verify(accessTokenIssuer, never()).issue(any());
        verify(refreshTokenService, never()).issueFor(any());
    }

    @Test
    void refreshRejectsTokenWhoseUserNoLongerExists() {
        when(refreshTokenService.consume("old-raw")).thenReturn(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(InvalidRefreshTokenException.class, () -> service.refresh("old-raw"));
        verify(refreshTokenService, never()).issueFor(any());
    }

    @Test
    void logoutRevokesTheRefreshToken() {
        service.logout("raw");

        verify(refreshTokenService).revoke("raw");
    }
}