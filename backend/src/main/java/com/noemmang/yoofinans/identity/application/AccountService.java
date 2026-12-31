package com.noemmang.yoofinans.identity.application;

import com.noemmang.yoofinans.identity.domain.PasswordTooLongException;
import com.noemmang.yoofinans.identity.domain.User;
import com.noemmang.yoofinans.identity.domain.UserNotFoundException;
import com.noemmang.yoofinans.identity.domain.WrongPasswordException;
import java.nio.charset.StandardCharsets;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Casos de uso de la cuenta propia: cambiar la contraseña y borrarla; ambos exigen la contraseña actual
@Service
@Profile("!ingestion")
public class AccountService {

    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;
    private final RefreshTokenRepository refreshTokenRepository;
    private final RefreshTokenService refreshTokenService;
    private final AccessTokenIssuer accessTokenIssuer;
    private final PasswordResetTokenRepository resetTokenRepository;

    public AccountService(UserRepository userRepository, PasswordHasher passwordHasher,
                          RefreshTokenRepository refreshTokenRepository, RefreshTokenService refreshTokenService,
                          AccessTokenIssuer accessTokenIssuer, PasswordResetTokenRepository resetTokenRepository) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
        this.refreshTokenRepository = refreshTokenRepository;
        this.refreshTokenService = refreshTokenService;
        this.accessTokenIssuer = accessTokenIssuer;
        this.resetTokenRepository = resetTokenRepository;
    }

    // Guarda la contraseña nueva, cierra todas las sesiones y devuelve tokens nuevos para la que hace el cambio
    @Transactional
    public AuthTokens changePassword(Long userId, String currentPassword, String newPassword) {
        User user = verify(userId, currentPassword);
        if (isTooLong(newPassword)) {
            throw new PasswordTooLongException();
        }
        userRepository.updatePasswordHash(userId, passwordHasher.hash(newPassword));
        // Se borran, no se revocan: otra sesión que presentara uno revocado cerraría también la nueva
        refreshTokenRepository.deleteAllByUserId(userId);
        // Un enlace de recuperación pendiente deja de valer
        resetTokenRepository.deleteAllByUserId(userId);
        return new AuthTokens(accessTokenIssuer.issue(user), refreshTokenService.issueFor(userId));
    }

    // Borra el usuario; la base de datos elimina en cascada todo lo suyo
    @Transactional
    public void delete(Long userId, String password) {
        verify(userId, password);
        userRepository.deleteById(userId);
    }

    // Devuelve el usuario si la contraseña es la suya
    private User verify(Long userId, String password) {
        User user = userRepository.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
        if (isTooLong(password) || !passwordHasher.matches(password, user.passwordHash())) {
            throw new WrongPasswordException();
        }
        return user;
    }

    // bcrypt solo admite 72 bytes
    private boolean isTooLong(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length > 72;
    }
}
