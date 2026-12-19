package com.noemmang.yoofinans;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Cliente HTTP de los tests de API contra el servidor real: envía peticiones y crea usuarios con sesión iniciada
public class ApiTestClient {

    private static final String PASSWORD = "secret-pass";

    private final HttpClient client = HttpClient.newHttpClient();
    private final int port;

    public ApiTestClient(int port) {
        this.port = port;
    }

    // Envía una petición al servidor de pruebas, con cuerpo JSON y token Bearer opcionales
    public HttpResponse<String> send(String method, String path, String json, String token) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .method(method, json == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(json));
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    // Registra un usuario con correo único, inicia sesión y devuelve su access token
    public String registerAndLogin() throws Exception {
        String credentials = "{\"email\":\"user-" + UUID.randomUUID() + "@example.com\",\"password\":\"" + PASSWORD + "\"}";
        assertEquals(201, send("POST", "/api/auth/register", credentials, null).statusCode());
        HttpResponse<String> login = send("POST", "/api/auth/login", credentials, null);
        assertEquals(200, login.statusCode());
        return textField(login.body(), "accessToken");
    }

    // Extrae el valor de un campo de texto de una respuesta JSON
    public static String textField(String body, String name) {
        Matcher matcher = Pattern.compile("\"" + name + "\":\"([^\"]+)\"").matcher(body);
        assertTrue(matcher.find());
        return matcher.group(1);
    }

    // Extrae el valor de un campo entero de una respuesta JSON
    public static String integerField(String body, String name) {
        Matcher matcher = Pattern.compile("\"" + name + "\":(\\d+)").matcher(body);
        assertTrue(matcher.find());
        return matcher.group(1);
    }
}