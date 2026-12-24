package com.noemmang.yoofinans.notifications.adapter.in;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.noemmang.yoofinans.ApiTestClient;
import com.noemmang.yoofinans.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;

// Campana contra el servidor real: bienvenida al registrarse, leer, descartar y acceso por usuario
@IntegrationTest
class NotificationApiIntegrationTest {

    @LocalServerPort int port;

    private ApiTestClient api;

    @BeforeEach
    void setUp() {
        api = new ApiTestClient(port);
    }

    private String body(String path, String token) throws Exception {
        return api.send("GET", path, null, token).body();
    }

    private int status(String method, String path, String token) throws Exception {
        return api.send(method, path, null, token).statusCode();
    }

    @Test
    void aNewAccountHasAnUnreadWelcomeThatCanBeRead() throws Exception {
        String token = api.registerAndLogin();
        String inbox = body("/api/notifications", token);
        assertTrue(inbox.contains("\"type\":\"WELCOME\""), inbox);
        assertEquals("{\"count\":1}", body("/api/notifications/unread-count", token));

        String id = ApiTestClient.integerField(inbox, "id");
        assertEquals(204, status("POST", "/api/notifications/" + id + "/read", token));

        assertEquals("{\"count\":0}", body("/api/notifications/unread-count", token));
    }

    @Test
    void onlyTheOwnerCanReadOrDiscardANotification() throws Exception {
        String owner = api.registerAndLogin();
        String id = ApiTestClient.integerField(body("/api/notifications", owner), "id");
        String other = api.registerAndLogin();

        assertEquals(404, status("POST", "/api/notifications/" + id + "/read", other));
        assertEquals(404, status("DELETE", "/api/notifications/" + id, other));
        assertEquals(204, status("DELETE", "/api/notifications/" + id, owner));
    }

    @Test
    void readAllAndDiscardAllEmptyTheBell() throws Exception {
        String token = api.registerAndLogin();

        assertEquals(204, status("POST", "/api/notifications/read-all", token));
        assertEquals("{\"count\":0}", body("/api/notifications/unread-count", token));
        assertEquals(204, status("DELETE", "/api/notifications", token));
        assertTrue(body("/api/notifications", token).contains("\"items\":[]"));
    }

    @Test
    void requiresASession() throws Exception {
        assertEquals(401, status("GET", "/api/notifications", null));
    }
}
