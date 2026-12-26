package com.noemmang.yoofinans.identity.adapter.in;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.noemmang.yoofinans.IntegrationTest;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;

// CORS: solo el origen del frontend pasa la petición previa del navegador
@IntegrationTest
class CorsApiIntegrationTest {

    @LocalServerPort
    private int port;

    @Test
    void allowsThePreflightOfTheFrontendOrigin() throws Exception {
        HttpResponse<Void> response = preflight("http://localhost:4200");
        assertEquals(200, response.statusCode());
        assertEquals("http://localhost:4200",
                response.headers().firstValue("Access-Control-Allow-Origin").orElse(null));
    }

    @Test
    void rejectsThePreflightOfAnotherOrigin() throws Exception {
        assertEquals(403, preflight("https://example.com").statusCode());
    }

    private HttpResponse<Void> preflight(String origin) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/portfolios"))
                .header("Origin", origin)
                .header("Access-Control-Request-Method", "GET")
                .header("Access-Control-Request-Headers", "authorization")
                .method("OPTIONS", HttpRequest.BodyPublishers.noBody())
                .build();
        return HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.discarding());
    }
}
