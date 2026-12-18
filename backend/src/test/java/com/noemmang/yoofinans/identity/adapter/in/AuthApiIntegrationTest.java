package com.noemmang.yoofinans.identity.adapter.in;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.noemmang.yoofinans.IntegrationTest;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;

// API de autenticación contra el servidor real: registro, login, renovación, cierre de sesión, rutas públicas y protegidas
@IntegrationTest
class AuthApiIntegrationTest {

    private static final String PASSWORD = "secret-pass";

    @Value("${local.server.port}") int port;

    private final HttpClient client = HttpClient.newHttpClient();

    // Envía una petición al servidor de pruebas, con cuerpo JSON y token Bearer opcionales
    private HttpResponse<String> send(String method, String path, String json, String token) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .method(method, json == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(json));
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    // Correo distinto en cada test porque la base de datos se comparte entre ellos
    private static String uniqueEmail() {
        return "user-" + UUID.randomUUID() + "@example.com";
    }

    private static String credentials(String email, String password) {
        return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
    }

    private static String refreshBody(String refreshToken) {
        return "{\"refreshToken\":\"" + refreshToken + "\"}";
    }

    // Extrae el valor de un campo de texto de una respuesta JSON
    private static String field(String body, String name) {
        Matcher matcher = Pattern.compile("\"" + name + "\":\"([^\"]+)\"").matcher(body);
        assertTrue(matcher.find());
        return matcher.group(1);
    }

    // Registra un usuario nuevo, hace login y devuelve el cuerpo de la respuesta con los dos tokens
    private String registerAndLogin() throws Exception {
        String email = uniqueEmail();
        send("POST", "/api/auth/register", credentials(email, PASSWORD), null);
        HttpResponse<String> response = send("POST", "/api/auth/login", credentials(email, PASSWORD), null);
        assertEquals(200, response.statusCode());
        return response.body();
    }

    @Test
    void registersUserAndReturnsIdAndEmail() throws Exception {
        String email = uniqueEmail();

        HttpResponse<String> response = send("POST", "/api/auth/register", credentials(email, PASSWORD), null);

        assertEquals(201, response.statusCode());
        assertTrue(response.body().contains("\"email\":\"" + email + "\""));
        assertTrue(!response.body().contains("password"));
    }

    @Test
    void rejectsSecondRegistrationWithSameEmailIgnoringCase() throws Exception {
        String email = uniqueEmail();
        send("POST", "/api/auth/register", credentials(email, PASSWORD), null);

        HttpResponse<String> response = send("POST", "/api/auth/register", credentials(email.toUpperCase(), PASSWORD), null);

        assertEquals(409, response.statusCode());
        assertEquals("{\"code\":\"EMAIL_ALREADY_REGISTERED\"}", response.body());
    }

    @Test
    void rejectsShortPasswordWithValidationCode() throws Exception {
        HttpResponse<String> response = send("POST", "/api/auth/register", credentials(uniqueEmail(), "short"), null);

        assertEquals(400, response.statusCode());
        assertEquals("{\"code\":\"VALIDATION_ERROR\"}", response.body());
    }

    @Test
    void rejectsMalformedJsonWithInvalidRequestCode() throws Exception {
        HttpResponse<String> response = send("POST", "/api/auth/register", "{not-json", null);

        assertEquals(400, response.statusCode());
        assertEquals("{\"code\":\"INVALID_REQUEST\"}", response.body());
    }

    @Test
    void loginReturnsAccessAndRefreshTokens() throws Exception {
        String body = registerAndLogin();

        assertNotEquals(field(body, "accessToken"), field(body, "refreshToken"));
        assertEquals("Bearer", field(body, "tokenType"));
    }

    @Test
    void logsInAndReadsOwnProfileWithTheToken() throws Exception {
        String email = uniqueEmail();
        send("POST", "/api/auth/register", credentials(email, PASSWORD), null);
        String body = send("POST", "/api/auth/login", credentials(email, PASSWORD), null).body();

        HttpResponse<String> me = send("GET", "/api/users/me", null, field(body, "accessToken"));

        assertEquals(200, me.statusCode());
        assertTrue(me.body().contains("\"email\":\"" + email + "\""));
    }

    @Test
    void rejectsWrongPasswordAndUnknownEmailWithTheSameCode() throws Exception {
        String email = uniqueEmail();
        send("POST", "/api/auth/register", credentials(email, PASSWORD), null);

        HttpResponse<String> wrongPassword = send("POST", "/api/auth/login", credentials(email, "other-pass"), null);
        HttpResponse<String> unknownEmail = send("POST", "/api/auth/login", credentials(uniqueEmail(), PASSWORD), null);

        assertEquals(401, wrongPassword.statusCode());
        assertEquals("{\"code\":\"INVALID_CREDENTIALS\"}", wrongPassword.body());
        assertEquals(401, unknownEmail.statusCode());
        assertEquals("{\"code\":\"INVALID_CREDENTIALS\"}", unknownEmail.body());
    }

    @Test
    void refreshRotatesTheTokenAndTheNewAccessTokenWorks() throws Exception {
        String oldRefresh = field(registerAndLogin(), "refreshToken");

        HttpResponse<String> refreshed = send("POST", "/api/auth/refresh", refreshBody(oldRefresh), null);

        assertEquals(200, refreshed.statusCode());
        assertNotEquals(oldRefresh, field(refreshed.body(), "refreshToken"));
        assertEquals(200, send("GET", "/api/users/me", null, field(refreshed.body(), "accessToken")).statusCode());
    }

    @Test
    void reusingARotatedTokenRevokesTheWholeSession() throws Exception {
        String oldRefresh = field(registerAndLogin(), "refreshToken");
        String newRefresh = field(send("POST", "/api/auth/refresh", refreshBody(oldRefresh), null).body(), "refreshToken");

        HttpResponse<String> reuse = send("POST", "/api/auth/refresh", refreshBody(oldRefresh), null);
        HttpResponse<String> newTokenAfterReuse = send("POST", "/api/auth/refresh", refreshBody(newRefresh), null);

        assertEquals(401, reuse.statusCode());
        assertEquals("{\"code\":\"INVALID_REFRESH_TOKEN\"}", reuse.body());
        assertEquals(401, newTokenAfterReuse.statusCode());
        assertEquals("{\"code\":\"INVALID_REFRESH_TOKEN\"}", newTokenAfterReuse.body());
    }

    @Test
    void logoutRevokesTheRefreshToken() throws Exception {
        String refresh = field(registerAndLogin(), "refreshToken");

        HttpResponse<String> logout = send("POST", "/api/auth/logout", refreshBody(refresh), null);
        HttpResponse<String> refreshAfterLogout = send("POST", "/api/auth/refresh", refreshBody(refresh), null);

        assertEquals(204, logout.statusCode());
        assertEquals(401, refreshAfterLogout.statusCode());
        assertEquals("{\"code\":\"INVALID_REFRESH_TOKEN\"}", refreshAfterLogout.body());
    }

    @Test
    void logoutWithUnknownTokenStillReturnsNoContent() throws Exception {
        HttpResponse<String> response = send("POST", "/api/auth/logout", refreshBody("unknown-token"), null);

        assertEquals(204, response.statusCode());
    }

    @Test
    void refreshRejectsUnknownToken() throws Exception {
        HttpResponse<String> response = send("POST", "/api/auth/refresh", refreshBody("unknown-token"), null);

        assertEquals(401, response.statusCode());
        assertEquals("{\"code\":\"INVALID_REFRESH_TOKEN\"}", response.body());
    }

    @Test
    void refreshRejectsBlankTokenWithValidationCode() throws Exception {
        HttpResponse<String> response = send("POST", "/api/auth/refresh", refreshBody(""), null);

        assertEquals(400, response.statusCode());
        assertEquals("{\"code\":\"VALIDATION_ERROR\"}", response.body());
    }

    @Test
    void protectedEndpointRequiresToken() throws Exception {
        HttpResponse<String> response = send("GET", "/api/users/me", null, null);

        assertEquals(401, response.statusCode());
        assertEquals("{\"code\":\"UNAUTHORIZED\"}", response.body());
    }

    @Test
    void rejectsInvalidToken() throws Exception {
        HttpResponse<String> response = send("GET", "/api/users/me", null, "not.a.valid-token");

        assertEquals(401, response.statusCode());
        assertEquals("{\"code\":\"UNAUTHORIZED\"}", response.body());
    }

    @Test
    void catalogStaysPublic() throws Exception {
        HttpResponse<String> response = send("GET", "/api/instruments", null, null);

        assertEquals(200, response.statusCode());
    }
}