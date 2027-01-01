package com.noemmang.yoofinans.identity.adapter.out;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.noemmang.yoofinans.IntegrationTest;
import com.noemmang.yoofinans.identity.application.RefreshTokenRepository;
import com.noemmang.yoofinans.identity.application.UserRepository;
import com.noemmang.yoofinans.identity.domain.RefreshToken;
import com.noemmang.yoofinans.identity.domain.User;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

// Persistencia de refresh tokens contra PostgreSQL real: lectura, revocación atómica y restricciones de la tabla
@IntegrationTest
@Transactional
class RefreshTokenRepositoryIntegrationTest {

    private static final String INSERT_TOKEN =
            "insert into refresh_tokens (user_id, token_hash, expires_at) values (?, ?, now() + interval '1 day')";
    private static final String HASH_A = "a".repeat(64);
    private static final String HASH_B = "b".repeat(64);
    private static final String HASH_C = "c".repeat(64);

    @Autowired RefreshTokenRepository refreshTokenRepository;
    @Autowired UserRepository userRepository;
    @Autowired JdbcTemplate jdbcTemplate;

    // Crea un usuario con correo único y devuelve su id
    private Long newUserId() {
        return userRepository.save(new User(null, "user-" + UUID.randomUUID() + "@example.com", "HASHED", null)).id();
    }

    // Guarda un token activo del usuario con el hash dado
    private RefreshToken saveToken(Long userId, String tokenHash) {
        return refreshTokenRepository.save(
                new RefreshToken(null, userId, tokenHash, Instant.now().plusSeconds(3600), null, null));
    }

    @Test
    void savesTokenAndFindsItByHash() {
        Long userId = newUserId();

        RefreshToken saved = saveToken(userId, HASH_A);

        assertNotNull(saved.id());
        assertNotNull(saved.createdAt());
        assertNull(saved.revokedAt());
        assertEquals(saved, refreshTokenRepository.findByTokenHash(HASH_A).orElseThrow());
    }

    @Test
    void revokesAnActiveTokenOnlyOnce() {
        RefreshToken saved = saveToken(newUserId(), HASH_A);

        assertTrue(refreshTokenRepository.revokeIfActive(saved.id(), Instant.now()));
        assertFalse(refreshTokenRepository.revokeIfActive(saved.id(), Instant.now()));
        assertTrue(refreshTokenRepository.findByTokenHash(HASH_A).orElseThrow().isRevoked());
    }

    @Test
    void revokeAllOnlyTouchesTheActiveTokensOfThatUser() {
        Long userId = newUserId();
        Long otherUserId = newUserId();
        RefreshToken alreadyRevoked = saveToken(userId, HASH_A);
        saveToken(userId, HASH_B);
        saveToken(otherUserId, HASH_C);
        refreshTokenRepository.revokeIfActive(alreadyRevoked.id(), Instant.now().minusSeconds(60));
        Instant firstRevocation = refreshTokenRepository.findByTokenHash(HASH_A).orElseThrow().revokedAt();

        refreshTokenRepository.revokeAllActiveByUserId(userId, Instant.now());

        assertEquals(firstRevocation, refreshTokenRepository.findByTokenHash(HASH_A).orElseThrow().revokedAt());
        assertTrue(refreshTokenRepository.findByTokenHash(HASH_B).orElseThrow().isRevoked());
        assertFalse(refreshTokenRepository.findByTokenHash(HASH_C).orElseThrow().isRevoked());
    }

    @Test
    void rejectsDuplicateTokenHashInDatabase() {
        Long userId = newUserId();
        jdbcTemplate.update(INSERT_TOKEN, userId, HASH_A);

        assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update(INSERT_TOKEN, userId, HASH_A));
    }

    @Test
    void rejectsTokenHashWithUppercaseInDatabase() {
        Long userId = newUserId();

        assertThrows(DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(INSERT_TOKEN, userId, "A".repeat(64)));
    }

    @Test
    void rejectsTokenHashWithWrongLengthInDatabase() {
        Long userId = newUserId();

        assertThrows(DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(INSERT_TOKEN, userId, "a".repeat(63)));
    }

    @Test
    void rejectsTokenOfAnUnknownUserInDatabase() {
        assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update(INSERT_TOKEN, -1L, HASH_A));
    }

    @Test
    void deletesTheTokensOfADeletedUser() {
        Long userId = newUserId();
        jdbcTemplate.update(INSERT_TOKEN, userId, HASH_A);

        jdbcTemplate.update("delete from users where id = ?", userId);

        Integer remaining = jdbcTemplate.queryForObject(
                "select count(*) from refresh_tokens where user_id = ?", Integer.class, userId);
        assertEquals(0, remaining);
    }

    @Test
    void deletesExpiredTokensButKeepsRevokedOnesStillAlive() {
        Long userId = newUserId();
        RefreshToken revoked = saveToken(userId, HASH_A);
        refreshTokenRepository.revokeIfActive(revoked.id(), Instant.now());
        refreshTokenRepository.save(
                new RefreshToken(null, userId, HASH_B, Instant.now().minusSeconds(60), null, null));

        refreshTokenRepository.deleteExpiredBefore(Instant.now());

        assertTrue(refreshTokenRepository.findByTokenHash(HASH_A).isPresent());
        assertTrue(refreshTokenRepository.findByTokenHash(HASH_B).isEmpty());
    }
}
