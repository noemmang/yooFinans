package com.noemmang.yoofinans.identity.adapter.in;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.noemmang.yoofinans.ApiTestClient;
import com.noemmang.yoofinans.IntegrationTest;
import java.net.http.HttpResponse;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;

// API del perfil contra el servidor real: guardar y leer nombre y foto, nombre único, validaciones y autenticación
@IntegrationTest
class UserProfileApiIntegrationTest {

    private static final String PROFILE_PATH = "/api/users/me/profile";
    private static final String AVATAR = "data:image/jpeg;base64,/9j/AAAA";

    @Value("${local.server.port}") int port;

    private ApiTestClient api;

    @BeforeEach
    void setUp() {
        api = new ApiTestClient(port);
    }

    // Nombre distinto en cada test porque la base de datos se comparte entre ellos
    private static String uniqueUsername() {
        return "u" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }

    // Cuerpo JSON del perfil; la foto va entre comillas o como null
    private static String profileJson(String username, String avatar) {
        String avatarJson = avatar == null ? "null" : "\"" + avatar + "\"";
        return "{\"username\":\"" + username + "\",\"avatar\":" + avatarJson + "}";
    }

    private HttpResponse<String> saveProfile(String token, String username, String avatar) throws Exception {
        return api.send("PUT", PROFILE_PATH, profileJson(username, avatar), token);
    }

    @Test
    void aNewUserHasNoUsernameAndNoAvatar() throws Exception {
        String token = api.registerAndLogin();

        HttpResponse<String> response = api.send("GET", "/api/users/me", null, token);

        assertEquals(200, response.statusCode());
        assertFalse(response.body().contains("\"username\":\""));
        assertFalse(response.body().contains("\"avatar\":\""));
    }

    @Test
    void savesUsernameAndAvatarAndReturnsThemFromMe() throws Exception {
        String token = api.registerAndLogin();
        String username = uniqueUsername();

        HttpResponse<String> saved = saveProfile(token, username, AVATAR);
        HttpResponse<String> me = api.send("GET", "/api/users/me", null, token);

        assertEquals(200, saved.statusCode());
        assertTrue(saved.body().contains("\"username\":\"" + username + "\""));
        assertTrue(me.body().contains("\"username\":\"" + username + "\""));
        assertTrue(me.body().contains("\"avatar\":\"" + AVATAR + "\""));
    }

    @Test
    void removesTheAvatarWhenNullIsSent() throws Exception {
        String token = api.registerAndLogin();
        String username = uniqueUsername();
        saveProfile(token, username, AVATAR);

        saveProfile(token, username, null);

        String me = api.send("GET", "/api/users/me", null, token).body();
        assertTrue(me.contains("\"username\":\"" + username + "\""));
        assertFalse(me.contains("\"avatar\":\""));
    }

    @Test
    void allowsSavingTheSameUsernameAgain() throws Exception {
        String token = api.registerAndLogin();
        String username = uniqueUsername();
        saveProfile(token, username, null);

        assertEquals(200, saveProfile(token, username, AVATAR).statusCode());
    }

    @Test
    void rejectsAUsernameOfAnotherUserIgnoringCase() throws Exception {
        String username = uniqueUsername();
        saveProfile(api.registerAndLogin(), username, null);

        HttpResponse<String> response = saveProfile(api.registerAndLogin(), username.toUpperCase(), null);

        assertEquals(409, response.statusCode());
        assertEquals("USERNAME_ALREADY_USED", ApiTestClient.textField(response.body(), "code"));
    }

    @Test
    void rejectsAnInvalidUsername() throws Exception {
        HttpResponse<String> response = saveProfile(api.registerAndLogin(), "a b", null);

        assertEquals(400, response.statusCode());
        assertEquals("INVALID_USERNAME", ApiTestClient.textField(response.body(), "code"));
    }

    @Test
    void rejectsAnAvatarThatIsNotAJpeg() throws Exception {
        HttpResponse<String> response = saveProfile(api.registerAndLogin(), uniqueUsername(), "data:image/png;base64,AAAA");

        assertEquals(400, response.statusCode());
        assertEquals("INVALID_AVATAR", ApiTestClient.textField(response.body(), "code"));
    }

    @Test
    void rejectsAnOversizedAvatarAsAValidationError() throws Exception {
        String tooBig = "data:image/jpeg;base64," + "A".repeat(30_000);

        HttpResponse<String> response = saveProfile(api.registerAndLogin(), uniqueUsername(), tooBig);

        assertEquals(400, response.statusCode());
        assertEquals("VALIDATION_ERROR", ApiTestClient.textField(response.body(), "code"));
    }

    @Test
    void rejectsABodyWithoutUsername() throws Exception {
        HttpResponse<String> response = api.send("PUT", PROFILE_PATH, "{\"avatar\":null}", api.registerAndLogin());

        assertEquals(400, response.statusCode());
        assertEquals("VALIDATION_ERROR", ApiTestClient.textField(response.body(), "code"));
    }

    @Test
    void requiresAuthenticationToSaveTheProfile() throws Exception {
        assertEquals(401, saveProfile(null, uniqueUsername(), null).statusCode());
    }
}
