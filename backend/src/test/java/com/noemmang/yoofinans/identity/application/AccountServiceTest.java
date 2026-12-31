package com.noemmang.yoofinans.identity.application;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.noemmang.yoofinans.identity.domain.User;
import com.noemmang.yoofinans.identity.domain.WrongPasswordException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// Cuenta: la contraseña actual es obligatoria y cambiarla cierra las sesiones
class AccountServiceTest {

    private final UserRepository users = mock(UserRepository.class);
    private final PasswordHasher hasher = mock(PasswordHasher.class);
    private final RefreshTokenRepository tokens = mock(RefreshTokenRepository.class);
    private final PasswordResetTokenRepository resetTokens = mock(PasswordResetTokenRepository.class);
    private final AccountService service = new AccountService(users, hasher, tokens,
            mock(RefreshTokenService.class), mock(AccessTokenIssuer.class), resetTokens);

    @BeforeEach
    void existingUser() {
        when(users.findById(1L)).thenReturn(Optional.of(new User(1L, "a@example.com", "old-hash", null)));
        when(hasher.matches("right-pass", "old-hash")).thenReturn(true);
    }

    @Test
    void changingThePasswordStoresTheHashAndDeletesTheSessions() {
        when(hasher.hash("new-password")).thenReturn("new-hash");
        service.changePassword(1L, "right-pass", "new-password");
        verify(users).updatePasswordHash(1L, "new-hash");
        verify(tokens).deleteAllByUserId(1L);
        verify(resetTokens).deleteAllByUserId(1L);
    }

    @Test
    void rejectsAWrongPasswordWithoutChangingAnything() {
        assertThrows(WrongPasswordException.class, () -> service.changePassword(1L, "bad-pass", "new-password"));
        assertThrows(WrongPasswordException.class, () -> service.delete(1L, "bad-pass"));
        verify(users, never()).deleteById(any());
        verify(tokens, never()).deleteAllByUserId(any());
    }

    @Test
    void deletesTheAccountWithTheRightPassword() {
        service.delete(1L, "right-pass");
        verify(users).deleteById(1L);
    }
}
