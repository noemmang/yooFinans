package com.noemmang.yoofinans.identity.application;

import com.noemmang.yoofinans.identity.domain.EmailAlreadyRegisteredException;
import com.noemmang.yoofinans.identity.domain.InvalidCredentialsException;
import com.noemmang.yoofinans.identity.domain.InvalidRefreshTokenException;
import com.noemmang.yoofinans.identity.domain.PasswordTooLongException;
import com.noemmang.yoofinans.identity.domain.User;
import com.noemmang.yoofinans.notifications.application.NotificationService;
import com.noemmang.yoofinans.notifications.domain.Notification;
import java.nio.charset.StandardCharsets;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Casos de uso de registro, login, renovación y cierre de sesión; no existe en el Job de ingestión, que no tiene API ni clave de firma
@Service
@Profile("!ingestion")
public class AuthenticationService {

    // Límite del algoritmo bcrypt: ignora lo que pase de 72 bytes
    private static final int MAX_PASSWORD_BYTES = 72;

    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;
    private final AccessTokenIssuer accessTokenIssuer;
    private final RefreshTokenService refreshTokenService;

    private final NotificationService notificationService;

    public AuthenticationService(UserRepository userRepository, PasswordHasher passwordHasher,
                                 AccessTokenIssuer accessTokenIssuer, RefreshTokenService refreshTokenService,
                                 NotificationService notificationService) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
        this.accessTokenIssuer = accessTokenIssuer;
        this.refreshTokenService = refreshTokenService;
        this.notificationService = notificationService;
    }

    // Registra un usuario con el correo normalizado y la contraseña hasheada; lanza si la contraseña es demasiado larga o el correo ya existe
    @Transactional
    public User register(String email, String rawPassword) {
        if (isTooLong(rawPassword)) {
            throw new PasswordTooLongException();
        }
        String normalizedEmail = User.normalizeEmail(email);
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new EmailAlreadyRegisteredException();
        }
        User user = userRepository.save(new User(null, normalizedEmail, passwordHasher.hash(rawPassword), null));
        notificationService.publish(Notification.welcome(user.id()));
        return user;
    }

    // Comprueba correo y contraseña y devuelve access y refresh token; lanza InvalidCredentialsException si no coinciden
    @Transactional
    public AuthTokens login(String email, String rawPassword) {
        User user = userRepository.findByEmail(User.normalizeEmail(email))
                .orElseThrow(InvalidCredentialsException::new);
        if (isTooLong(rawPassword) || !passwordHasher.matches(rawPassword, user.passwordHash())) {
            throw new InvalidCredentialsException();
        }
        return issueTokens(user);
    }

    // Cambia un refresh token por un par nuevo (el viejo queda revocado); sin rollback para que la revocación por reutilización se conserve
    @Transactional(noRollbackFor = InvalidRefreshTokenException.class)
    public AuthTokens refresh(String rawRefreshToken) {
        Long userId = refreshTokenService.consume(rawRefreshToken);
        User user = userRepository.findById(userId).orElseThrow(InvalidRefreshTokenException::new);
        return issueTokens(user);
    }

    // Cierra la sesión revocando el refresh token; si no existe no hace nada
    @Transactional
    public void logout(String rawRefreshToken) {
        refreshTokenService.revoke(rawRefreshToken);
    }

    // Emite el access token y un refresh token nuevo para el usuario
    private AuthTokens issueTokens(User user) {
        return new AuthTokens(accessTokenIssuer.issue(user), refreshTokenService.issueFor(user.id()));
    }

    // Indica si la contraseña, en bytes UTF-8, supera el máximo del hash
    private boolean isTooLong(String rawPassword) {
        return rawPassword.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES;
    }
}