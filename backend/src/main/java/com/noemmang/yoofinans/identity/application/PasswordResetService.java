package com.noemmang.yoofinans.identity.application;

import com.noemmang.yoofinans.identity.domain.InvalidResetTokenException;
import com.noemmang.yoofinans.identity.domain.PasswordResetToken;
import com.noemmang.yoofinans.identity.domain.PasswordTooLongException;
import com.noemmang.yoofinans.identity.domain.User;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Casos de uso de la contraseña olvidada: pedir el enlace por correo y usarlo
@Service
@Profile("!ingestion")
public class PasswordResetService {

    // Vida del enlace y espera mínima entre dos correos a la misma cuenta
    private static final Duration LIFETIME = Duration.ofMinutes(30);
    private static final Duration COOLDOWN = Duration.ofMinutes(2);

    private final SecureRandom secureRandom = new SecureRandom();
    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;
    private final PasswordResetTokenRepository resetTokenRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetMailer mailer;

    public PasswordResetService(UserRepository userRepository, PasswordHasher passwordHasher,
                                PasswordResetTokenRepository resetTokenRepository,
                                RefreshTokenRepository refreshTokenRepository, PasswordResetMailer mailer) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
        this.resetTokenRepository = resetTokenRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.mailer = mailer;
    }

    // Envía un enlace nuevo si el correo tiene cuenta; si no, no hace nada y quien llama no nota la diferencia
    @Transactional
    public void request(String email, String language) {
        userRepository.findByEmail(User.normalizeEmail(email)).ifPresent(user -> sendLink(user, language));
    }

    // Cambia la contraseña con un enlace válido, que queda gastado, y cierra todas las sesiones
    @Transactional
    public void reset(String rawToken, String newPassword) {
        // bcrypt solo admite 72 bytes; se comprueba antes para no gastar el enlace
        if (newPassword.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new PasswordTooLongException();
        }
        PasswordResetToken token = resetTokenRepository.findByTokenHash(RefreshTokenService.hash(rawToken))
                .orElseThrow(InvalidResetTokenException::new);
        // El borrado decide quién gana si dos peticiones usan el mismo enlace a la vez
        if (token.isExpiredAt(Instant.now()) || !resetTokenRepository.deleteById(token.id())) {
            throw new InvalidResetTokenException();
        }
        userRepository.updatePasswordHash(token.userId(), passwordHasher.hash(newPassword));
        refreshTokenRepository.deleteAllByUserId(token.userId());
        resetTokenRepository.deleteAllByUserId(token.userId());
    }

    // Sustituye los enlaces anteriores por uno nuevo y lo envía; se guarda solo su hash
    private void sendLink(User user, String language) {
        Instant now = Instant.now();
        if (resetTokenRepository.existsCreatedAfter(user.id(), now.minus(COOLDOWN))) {
            return;
        }
        byte[] randomBytes = new byte[32];
        secureRandom.nextBytes(randomBytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
        resetTokenRepository.deleteAllByUserId(user.id());
        resetTokenRepository.save(new PasswordResetToken(
                null, user.id(), RefreshTokenService.hash(rawToken), now.plus(LIFETIME), now));
        mailer.send(user.email(), rawToken, language);
    }
}
