package com.noemmang.yoofinans.identity.adapter.in;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.noemmang.yoofinans.ApiTestClient;
import com.noemmang.yoofinans.IntegrationTest;
import com.noemmang.yoofinans.identity.application.PasswordResetTokenRepository;
import com.noemmang.yoofinans.identity.application.RefreshTokenService;
import com.noemmang.yoofinans.identity.domain.PasswordResetToken;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;

// API de la contraseña olvidada contra la base real: respuesta igual con o sin cuenta y enlace de un solo uso
@IntegrationTest
class PasswordResetApiIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private PasswordResetTokenRepository resetTokens;

    @Test
    void answersTheSameWithAndWithoutAccount() throws Exception {
        ApiTestClient api = new ApiTestClient(port);
        String email = "reset-" + UUID.randomUUID() + "@example.com";
        api.send("POST", "/api/auth/register", credentials(email, "secret-pass"), null);

        assertEquals(202, forgot(api, email));
        assertEquals(202, forgot(api, "nobody-" + UUID.randomUUID() + "@example.com"));
    }

    @Test
    void theLinkChangesThePasswordOnlyOnce() throws Exception {
        ApiTestClient api = new ApiTestClient(port);
        String email = "reset-" + UUID.randomUUID() + "@example.com";
        String user = api.send("POST", "/api/auth/register", credentials(email, "secret-pass"), null).body();
        // El valor real solo viaja por correo: se guarda uno conocido
        String rawToken = UUID.randomUUID().toString();
        Long userId = Long.valueOf(ApiTestClient.integerField(user, "id"));
        resetTokens.save(new PasswordResetToken(null, userId, RefreshTokenService.hash(rawToken),
                Instant.now().plusSeconds(60), Instant.now()));
        String body = "{\"token\":\"" + rawToken + "\",\"newPassword\":\"another-pass\"}";

        assertEquals(204, api.send("POST", "/api/auth/password/reset", body, null).statusCode());
        var again = api.send("POST", "/api/auth/password/reset", body, null);

        assertEquals(400, again.statusCode());
        assertTrue(again.body().contains("INVALID_RESET_TOKEN"));
        assertEquals(200, api.send("POST", "/api/auth/login", credentials(email, "another-pass"), null).statusCode());
        assertEquals(401, api.send("POST", "/api/auth/login", credentials(email, "secret-pass"), null).statusCode());
    }

    private int forgot(ApiTestClient api, String email) throws Exception {
        String body = "{\"email\":\"" + email + "\",\"language\":\"es\"}";
        return api.send("POST", "/api/auth/password/forgot", body, null).statusCode();
    }

    private String credentials(String email, String password) {
        return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
    }
}
