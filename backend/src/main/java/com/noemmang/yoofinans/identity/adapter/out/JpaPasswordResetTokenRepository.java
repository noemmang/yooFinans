package com.noemmang.yoofinans.identity.adapter.out;

import com.noemmang.yoofinans.identity.application.PasswordResetTokenRepository;
import com.noemmang.yoofinans.identity.domain.PasswordResetToken;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Repository;

// Implementa el puerto de enlaces de recuperación con JPA
@Repository
class JpaPasswordResetTokenRepository implements PasswordResetTokenRepository {

    private final SpringDataPasswordResetTokenJpa jpa;

    JpaPasswordResetTokenRepository(SpringDataPasswordResetTokenJpa jpa) {
        this.jpa = jpa;
    }

    @Override
    public void save(PasswordResetToken token) {
        jpa.saveAndFlush(new PasswordResetTokenEntity(token));
    }

    @Override
    public Optional<PasswordResetToken> findByTokenHash(String tokenHash) {
        return jpa.findByTokenHash(tokenHash).map(PasswordResetTokenEntity::toDomain);
    }

    @Override
    public boolean existsCreatedAfter(Long userId, Instant instant) {
        return jpa.existsByUserIdAndCreatedAtAfter(userId, instant);
    }

    @Override
    public boolean deleteById(Long id) {
        return jpa.deleteToken(id) > 0;
    }

    @Override
    public void deleteAllByUserId(Long userId) {
        jpa.deleteAllOfUser(userId);
    }
}
