package com.noemmang.yoofinans.marketdata.adapter.in;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.noemmang.yoofinans.IntegrationTest;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;

// API contra el servidor real: el listado de mercado es público e incluye el catálogo inicial
@IntegrationTest
class MarketApiIntegrationTest {

    @Value("${local.server.port}") int port;

    @Test
    void listsTheCatalogWithoutToken() throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/instruments/market"))
                .GET().build();

        HttpResponse<String> response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("\"ticker\":\"SXR8\""));
        assertTrue(response.body().contains("\"ticker\":\"EUNL\""));
        assertTrue(response.body().contains("\"monthChange\""));
    }
}
