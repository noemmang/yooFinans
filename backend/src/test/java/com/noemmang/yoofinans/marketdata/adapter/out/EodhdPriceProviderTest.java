package com.noemmang.yoofinans.marketdata.adapter.out;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.noemmang.yoofinans.marketdata.domain.DailyClose;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

// Lectura de la respuesta de EODHD contra un servidor local, sin gastar llamadas ni exponer la clave
class EodhdPriceProviderTest {

    private HttpServer server;
    private final AtomicReference<String> requestedPath = new AtomicReference<>();

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void readsTheNetAssetValueOfEachDate() throws IOException {
        EodhdPriceProvider provider = provider(200,
                "[{\"date\":\"2026-12-24\",\"close\":65.0124,\"volume\":0}]");

        List<DailyClose> closes = provider.fetchDailyCloses("IE00B03HCZ61", "XXXX");

        assertEquals(List.of(new DailyClose(LocalDate.of(2026, 12, 24), new BigDecimal("65.0124"))), closes);
        assertEquals("/api/eod/IE00B03HCZ61.EUFUND", requestedPath.get());
    }

    @Test
    void failsWithoutLeakingTheKey() throws IOException {
        EodhdPriceProvider provider = provider(403, "Forbidden");

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> provider.fetchDailyCloses("IE00B03HCZ61", "XXXX"));

        assertFalse(error.getMessage().contains("secret-key"));
    }

    // Arranca un servidor local que responde siempre lo mismo
    private EodhdPriceProvider provider(int status, String body) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            requestedPath.set(exchange.getRequestURI().getPath());
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        return new EodhdPriceProvider("http://127.0.0.1:" + server.getAddress().getPort(), "secret-key");
    }
}
