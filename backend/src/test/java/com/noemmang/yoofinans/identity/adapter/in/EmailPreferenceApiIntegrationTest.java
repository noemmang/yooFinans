package com.noemmang.yoofinans.identity.adapter.in;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.noemmang.yoofinans.ApiTestClient;
import com.noemmang.yoofinans.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;

// Avisos por correo: apagados al registrarse, se activan y desactivan, y solo con un idioma admitido
@IntegrationTest
class EmailPreferenceApiIntegrationTest {

    private static final String PATH = "/api/users/me/email-notifications";

    @Value("${local.server.port}") int port;

    private ApiTestClient api;

    @BeforeEach
    void setUp() {
        api = new ApiTestClient(port);
    }

    @Test
    void startsDisabledAndCanBeTurnedOnAndOff() throws Exception {
        String token = api.registerAndLogin();

        assertEquals("{\"enabled\":false}", api.send("GET", PATH, null, token).body());
        assertEquals(200, api.send("PUT", PATH, "{\"enabled\":true,\"language\":\"es\"}", token).statusCode());
        assertEquals("{\"enabled\":true}", api.send("GET", PATH, null, token).body());
        api.send("PUT", PATH, "{\"enabled\":false,\"language\":\"es\"}", token);
        assertEquals("{\"enabled\":false}", api.send("GET", PATH, null, token).body());
    }

    @Test
    void rejectsAnUnknownLanguageAndAnonymousRequests() throws Exception {
        String token = api.registerAndLogin();

        assertEquals(400, api.send("PUT", PATH, "{\"enabled\":true,\"language\":\"fr\"}", token).statusCode());
        assertEquals(401, api.send("GET", PATH, null, null).statusCode());
    }
}
