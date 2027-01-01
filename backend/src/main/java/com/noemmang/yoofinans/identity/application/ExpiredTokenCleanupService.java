package com.noemmang.yoofinans.identity.application;

import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Borra los refresh tokens caducados; no depende de JWT, así que vale en el Job
@Service
@Transactional
public class ExpiredTokenCleanupService {

    private final RefreshTokenRepository refreshTokenRepository;

    public ExpiredTokenCleanupService(RefreshTokenRepository refreshTokenRepository) {
        this.refreshTokenRepository = refreshTokenRepository;
    }

    // Devuelve cuántos ha borrado
    public int deleteExpired(Instant now) {
        return refreshTokenRepository.deleteExpiredBefore(now);
    }
}
