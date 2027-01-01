package com.noemmang.yoofinans.identity.adapter.out;

import com.noemmang.yoofinans.identity.application.RefreshTokenRepository;
import com.noemmang.yoofinans.identity.domain.RefreshToken;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// Implementa el puerto de refresh tokens con JPA y traduce entre entidad y dominio
@Repository
class JpaRefreshTokenRepository implements RefreshTokenRepository {

    private final SpringDataRefreshTokenJpa jpa;

    JpaRefreshTokenRepository(SpringDataRefreshTokenJpa jpa) {
        this.jpa = jpa;
    }

    @Override
    public RefreshToken save(RefreshToken token) {
        return jpa.saveAndFlush(new RefreshTokenEntity(token)).toDomain();
    }

    @Override
    public Optional<RefreshToken> findByTokenHash(String tokenHash) {
        return jpa.findByTokenHash(tokenHash).map(RefreshTokenEntity::toDomain);
    }

    @Override
    public boolean revokeIfActive(Long id, Instant revokedAt) {
        return jpa.revokeIfActive(id, revokedAt) > 0;
    }

    @Override
    public void revokeAllActiveByUserId(Long userId, Instant revokedAt) {
        jpa.revokeAllActiveByUserId(userId, revokedAt);
    }

    @Override
    public void deleteAllByUserId(Long userId) {
        jpa.deleteAllOfUser(userId);
    }

    @Override
    @Transactional
    public int deleteExpiredBefore(Instant instant) {
        return jpa.deleteExpiredBefore(instant);
    }
}
