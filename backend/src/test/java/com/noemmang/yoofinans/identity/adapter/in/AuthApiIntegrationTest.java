package com.noemmang.yoofinans.identity.adapter.in;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

// API de autenticación contra el servidor real: registro, login, token, rutas públicas y protegidas
@IntegrationTest
class AuthApiIntegrationTest {

    private static final String PASSWORD = "secret-pass";
    private static final Pattern TOKEN = Pattern.compile("\"accessToken\":\"([^\"]+)\"");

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

    // Hace login y devuelve el valor del token de la respuesta
    private String loginAndGetToken(String email) throws Exception {
        HttpResponse<String> response = send("POST", "/api/auth/login", credentials(email, PASSWORD), null);
        assertEquals(200, response.statusCode());
        Matcher matcher = TOKEN.matcher(response.body());
        assertTrue(matcher.find());
        return matcher.group(1);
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
    void logsInAndReadsOwnProfileWithTheToken() throws Exception {
        String email = uniqueEmail();
        send("POST", "/api/auth/register", credentials(email, PASSWORD), null);

        String token = loginAndGetToken(email);
        HttpResponse<String> me = send("GET", "/api/users/me", null, token);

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