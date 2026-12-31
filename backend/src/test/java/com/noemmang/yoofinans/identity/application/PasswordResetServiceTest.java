package com.noemmang.yoofinans.identity.application;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.noemmang.yoofinans.identity.domain.InvalidResetTokenException;
import com.noemmang.yoofinans.identity.domain.PasswordResetToken;
import com.noemmang.yoofinans.identity.domain.User;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// Contraseña olvidada: enlace solo para cuentas existentes, con espera entre envíos, caducidad y un solo uso
class PasswordResetServiceTest {

    private final UserRepository users = mock(UserRepository.class);
    private final PasswordHasher hasher = mock(PasswordHasher.class);
    private final PasswordResetTokenRepository resetTokens = mock(PasswordResetTokenRepository.class);
    private final RefreshTokenRepository sessions = mock(RefreshTokenRepository.class);
    private final PasswordResetMailer mailer = mock(PasswordResetMailer.class);
    private final PasswordResetService service = new PasswordResetService(users, hasher, resetTokens, sessions, mailer);

    @BeforeEach
    void existingUser() {
        when(users.findByEmail("a@example.com"))
                .thenReturn(Optional.of(new User(1L, "a@example.com", "old-hash", null)));
    }

    @Test
    void sendsALinkToAnExistingAccount() {
        service.request("  A@Example.com ", "es");
        verify(resetTokens).save(any());
        verify(mailer).send(eq("a@example.com"), any(), eq("es"));
    }

    @Test
    void sendsNothingToAnUnknownEmail() {
        service.request("nobody@example.com", "es");
        verify(mailer, never()).send(any(), any(), any());
    }

    @Test
    void doesNotSendASecondLinkDuringTheCooldown() {
        when(resetTokens.existsCreatedAfter(eq(1L), any())).thenReturn(true);
        service.request("a@example.com", "es");
        verify(mailer, never()).send(any(), any(), any());
    }

    @Test
    void changesThePasswordAndClosesTheSessions() {
        storedToken(Instant.now().plusSeconds(60));
        when(resetTokens.deleteById(5L)).thenReturn(true);
        when(hasher.hash("new-password")).thenReturn("new-hash");
        service.reset("raw", "new-password");
        verify(users).updatePasswordHash(1L, "new-hash");
        verify(sessions).deleteAllByUserId(1L);
    }

    @Test
    void rejectsAnExpiredLink() {
        storedToken(Instant.now().minusSeconds(1));
        assertThrows(InvalidResetTokenException.class, () -> service.reset("raw", "new-password"));
        verify(users, never()).updatePasswordHash(any(), any());
    }

    @Test
    void rejectsALinkAlreadyUsedByAnotherRequest() {
        storedToken(Instant.now().plusSeconds(60));
        when(resetTokens.deleteById(5L)).thenReturn(false);
        assertThrows(InvalidResetTokenException.class, () -> service.reset("raw", "new-password"));
        verify(users, never()).updatePasswordHash(any(), any());
    }

    // Deja guardado el enlace 'raw' del usuario 1 con esa caducidad
    private void storedToken(Instant expiresAt) {
        String hash = RefreshTokenService.hash("raw");
        when(resetTokens.findByTokenHash(hash))
                .thenReturn(Optional.of(new PasswordResetToken(5L, 1L, hash, expiresAt, Instant.now())));
    }
}
