package com.noemmang.yoofinans.identity.application;

import com.noemmang.yoofinans.identity.domain.InvalidRefreshTokenException;
import com.noemmang.yoofinans.identity.domain.RefreshToken;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Casos de uso de los refresh tokens: emitir, gastar (con rotación y detección de reutilización) y revocar
@Service
public class RefreshTokenService {

    // 32 bytes aleatorios: 256 bits de entropía, imposibles de adivinar
    private static final int TOKEN_BYTES = 32;

    private final SecureRandom secureRandom = new SecureRandom();
    private final RefreshTokenRepository refreshTokenRepository;
    private final RefreshTokenPolicy policy;

    public RefreshTokenService(RefreshTokenRepository refreshTokenRepository, RefreshTokenPolicy policy) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.policy = policy;
    }

    // Crea un token aleatorio para el usuario, guarda solo su hash y devuelve el valor en claro, que no se vuelve a ver
    @Transactional
    public String issueFor(Long userId) {
        byte[] randomBytes = new byte[TOKEN_BYTES];
        secureRandom.nextBytes(randomBytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
        Instant expiresAt = Instant.now().plus(policy.lifetime());
        refreshTokenRepository.save(new RefreshToken(null, userId, hash(rawToken), expiresAt, null, null));
        return rawToken;
    }

    // Gasta el token (queda revocado) y devuelve el id de su usuario; si estaba revocado se asume robo y se revocan todos los del usuario
    @Transactional(noRollbackFor = InvalidRefreshTokenException.class)
    public Long consume(String rawToken) {
        RefreshToken token = refreshTokenRepository.findByTokenHash(hash(rawToken))
                .orElseThrow(InvalidRefreshTokenException::new);
        Instant now = Instant.now();
        if (token.isRevoked()) {
            throw revokeSessionOnReuse(token.userId(), now);
        }
        if (token.isExpiredAt(now)) {
            throw new InvalidRefreshTokenException();
        }
        // Si otra petición lo gastó entre la lectura y ahora, también cuenta como reutilización
        if (!refreshTokenRepository.revokeIfActive(token.id(), now)) {
            throw revokeSessionOnReuse(token.userId(), now);
        }
        return token.userId();
    }

    // Revoca el token si existe; si no existe no hace nada, para no revelar qué tokens son válidos
    @Transactional
    public void revoke(String rawToken) {
        refreshTokenRepository.findByTokenHash(hash(rawToken))
                .ifPresent(token -> refreshTokenRepository.revokeIfActive(token.id(), Instant.now()));
    }

    // Devuelve el SHA-256 del token en hexadecimal minúscula, que es lo único que se guarda
    public static String hash(String rawToken) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }

    // Revoca todos los tokens activos del usuario y devuelve la excepción que debe lanzar el llamante
    private InvalidRefreshTokenException revokeSessionOnReuse(Long userId, Instant now) {
        refreshTokenRepository.revokeAllActiveByUserId(userId, now);
        return new InvalidRefreshTokenException();
    }
}