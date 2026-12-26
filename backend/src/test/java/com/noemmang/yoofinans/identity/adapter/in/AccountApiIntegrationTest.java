package com.noemmang.yoofinans.identity.adapter.in;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.noemmang.yoofinans.ApiTestClient;
import com.noemmang.yoofinans.IntegrationTest;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;

// Cambio de contraseña y borrado de cuenta contra el servidor y la base reales
@IntegrationTest
class AccountApiIntegrationTest {

    @LocalServerPort
    private int port;

    @Test
    void changesThePasswordClosesOtherSessionsAndDeletesTheAccount() throws Exception {
        ApiTestClient api = new ApiTestClient(port);
        String email = "account-" + UUID.randomUUID() + "@example.com";
        assertEquals(201, api.send("POST", "/api/auth/register", credentials(email, "first-pass"), null).statusCode());
        String first = api.send("POST", "/api/auth/login", credentials(email, "first-pass"), null).body();
        String otherRefresh = ApiTestClient.textField(
                api.send("POST", "/api/auth/login", credentials(email, "first-pass"), null).body(), "refreshToken");

        var changed = api.send("POST", "/api/users/me/password",
                "{\"currentPassword\":\"first-pass\",\"newPassword\":\"second-pass\"}",
                ApiTestClient.textField(first, "accessToken"));
        assertEquals(200, changed.statusCode());
        String token = ApiTestClient.textField(changed.body(), "accessToken");

        // La otra sesión ya no renueva y, al intentarlo, no cierra la nueva
        assertEquals(401, refresh(api, otherRefresh));
        assertEquals(200, refresh(api, ApiTestClient.textField(changed.body(), "refreshToken")));
        assertEquals(401, api.send("POST", "/api/auth/login", credentials(email, "first-pass"), null).statusCode());

        // La cartera comprueba que el borrado en cascada no falla
        assertEquals(201, api.send("POST", "/api/portfolios", "{\"name\":\"Temporal\"}", token).statusCode());
        assertEquals(400, api.send("POST", "/api/users/me/delete", "{\"password\":\"first-pass\"}", token).statusCode());
        assertEquals(204, api.send("POST", "/api/users/me/delete", "{\"password\":\"second-pass\"}", token).statusCode());
        assertEquals(401, api.send("POST", "/api/auth/login", credentials(email, "second-pass"), null).statusCode());
    }

    private int refresh(ApiTestClient api, String refreshToken) throws Exception {
        return api.send("POST", "/api/auth/refresh", "{\"refreshToken\":\"" + refreshToken + "\"}", null).statusCode();
    }

    private String credentials(String email, String password) {
        return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
    }
}
