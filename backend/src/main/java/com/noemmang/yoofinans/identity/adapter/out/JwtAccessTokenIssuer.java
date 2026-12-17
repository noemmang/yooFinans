package com.noemmang.yoofinans.identity.adapter.out;

import com.noemmang.yoofinans.identity.application.AccessToken;
import com.noemmang.yoofinans.identity.application.AccessTokenIssuer;
import com.noemmang.yoofinans.identity.domain.User;
import java.time.Duration;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

// Emite el JWT de acceso: sub es el id del usuario y además lleva su correo y la caducidad
@Component
@Profile("!ingestion")
class JwtAccessTokenIssuer implements AccessTokenIssuer {

    private final JwtEncoder jwtEncoder;
    private final Duration lifetime;

    JwtAccessTokenIssuer(JwtEncoder jwtEncoder, @Value("${yoofinans.security.access-token-minutes}") long minutes) {
        this.jwtEncoder = jwtEncoder;
        this.lifetime = Duration.ofMinutes(minutes);
    }

    // Firma un token para el usuario y devuelve su valor y su duración en segundos
    @Override
    public AccessToken issue(User user) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(String.valueOf(user.id()))
                .claim("email", user.email())
                .issuedAt(now)
                .expiresAt(now.plus(lifetime))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new AccessToken(token, lifetime.toSeconds());
    }
}