package com.noemmang.yoofinans.identity.adapter.in;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

// Límite por IP: ventana, rutas afectadas e IP real tras el ingress
class RateLimitFilterTest {

    private final RateLimitFilter filter = new RateLimitFilter(1, 1, 1);

    @Test
    void allowsAgainWhenTheWindowEnds() {
        RateLimiter limiter = new RateLimiter(2, Duration.ofMinutes(1));
        Instant start = Instant.parse("2026-12-26T10:00:00Z");
        assertTrue(limiter.tryAcquire("a", start));
        assertTrue(limiter.tryAcquire("a", start));
        assertFalse(limiter.tryAcquire("a", start.plusSeconds(59)));
        assertTrue(limiter.tryAcquire("b", start));
        assertTrue(limiter.tryAcquire("a", start.plusSeconds(60)));
    }

    @Test
    void rejectsASecondRegistrationFromTheSameAddressEvenWithAForgedHeader() throws Exception {
        assertEquals(200, send("/api/auth/register", "1.1.1.1, 9.9.9.9"));
        assertEquals(429, send("/api/auth/register", "2.2.2.2, 9.9.9.9"));
        assertEquals(200, send("/api/auth/register", "8.8.8.8"));
    }

    @Test
    void limitsRecoveryEmailsSeparatelyFromRegistrations() throws Exception {
        assertEquals(200, send("/api/auth/password/forgot", "7.7.7.7"));
        assertEquals(429, send("/api/auth/password/forgot", "7.7.7.7"));
        assertEquals(200, send("/api/auth/register", "7.7.7.7"));
    }

    @Test
    void doesNotLimitOtherRoutes() throws Exception {
        assertEquals(200, send("/api/auth/refresh", "9.9.9.9"));
        assertEquals(200, send("/api/auth/refresh", "9.9.9.9"));
    }

    // Pasa un POST por el filtro y devuelve el estado de la respuesta
    private int send(String path, String forwardedFor) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", path);
        request.setServletPath(path);
        request.addHeader("X-Forwarded-For", forwardedFor);
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        return response.getStatus();
    }
}
