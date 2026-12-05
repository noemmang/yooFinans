package com.noemmang.yoofinans.instruments.adapter.in;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.noemmang.yoofinans.IntegrationTest;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;

// API contra el servidor real: catálogo inicial y código de error de instrumento inexistente
@IntegrationTest
class InstrumentApiIntegrationTest {

    private static final String NOT_FOUND_BODY = "{\"code\":\"INSTRUMENT_NOT_FOUND\"}";

    @Value("${local.server.port}") int port;

    private final HttpClient client = HttpClient.newHttpClient();

    // Hace un GET al servidor de pruebas y devuelve la respuesta con el cuerpo como texto
    private HttpResponse<String> get(String path) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).GET().build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void listsTheInitialCatalog() throws Exception {
        HttpResponse<String> response = get("/api/instruments");

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("\"ticker\":\"SXR8\""));
        assertTrue(response.body().contains("\"ticker\":\"EUNL\""));
    }

    @Test
    void returnsNotFoundCodeForUnknownInstrument() throws Exception {
        HttpResponse<String> response = get("/api/instruments/999999");

        assertEquals(404, response.statusCode());
        assertEquals(NOT_FOUND_BODY, response.body());
    }

    @Test
    void returnsNotFoundCodeForPricesOfUnknownInstrument() throws Exception {
        HttpResponse<String> response = get("/api/instruments/999999/prices");

        assertEquals(404, response.statusCode());
        assertEquals(NOT_FOUND_BODY, response.body());
    }
}