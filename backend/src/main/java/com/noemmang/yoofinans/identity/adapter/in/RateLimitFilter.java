package com.noemmang.yoofinans.identity.adapter.in;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

// Limita registros, intentos de login y correos de recuperación por IP, porque el registro está abierto a cualquiera
@Component
@Profile("!ingestion")
class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimiter registrations;
    private final RateLimiter logins;
    private final RateLimiter resets;

    RateLimitFilter(@Value("${yoofinans.security.register-limit}") int registerLimit,
                    @Value("${yoofinans.security.login-limit}") int loginLimit,
                    @Value("${yoofinans.security.reset-limit}") int resetLimit) {
        this.registrations = new RateLimiter(registerLimit, Duration.ofHours(1));
        this.logins = new RateLimiter(loginLimit, Duration.ofMinutes(15));
        this.resets = new RateLimiter(resetLimit, Duration.ofHours(1));
    }

    // Responde 429 TOO_MANY_REQUESTS si la IP ha agotado su cupo; si no, la petición sigue
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        RateLimiter limiter = limiterFor(request);
        if (limiter != null && !limiter.tryAcquire(clientIp(request), Instant.now())) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write("{\"code\":\"TOO_MANY_REQUESTS\"}");
            return;
        }
        chain.doFilter(request, response);
    }

    // Se usa la ruta ya decodificada (getServletPath) para que no se esquive escribiendo la URL con %xx
    private RateLimiter limiterFor(HttpServletRequest request) {
        if (!"POST".equals(request.getMethod())) {
            return null;
        }
        return switch (request.getServletPath()) {
            case "/api/auth/register" -> registrations;
            case "/api/auth/password/forgot" -> resets;
            case "/api/auth/login", "/api/auth/password/reset", "/api/users/me/password", "/api/users/me/delete" -> logins;
            default -> null;
        };
    }

    // El ingress de Azure añade la IP real al final de X-Forwarded-For; lo anterior lo puede inventar el cliente
    static String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded == null || forwarded.isBlank()) {
            return request.getRemoteAddr();
        }
        return forwarded.substring(forwarded.lastIndexOf(',') + 1).trim();
    }
}
