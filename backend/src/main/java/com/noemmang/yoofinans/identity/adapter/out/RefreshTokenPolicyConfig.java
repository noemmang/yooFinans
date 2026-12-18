package com.noemmang.yoofinans.identity.adapter.out;

import com.noemmang.yoofinans.identity.application.RefreshTokenPolicy;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Lee la duración del refresh token de la configuración y la entrega a la capa de aplicación
@Configuration
class RefreshTokenPolicyConfig {

    // Crea la política con los días indicados en yoofinans.security.refresh-token-days
    @Bean
    RefreshTokenPolicy refreshTokenPolicy(@Value("${yoofinans.security.refresh-token-days}") long days) {
        return new RefreshTokenPolicy(Duration.ofDays(days));
    }
}