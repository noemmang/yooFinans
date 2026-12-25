package com.noemmang.yoofinans.simulation.adapter.in;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.noemmang.yoofinans.ApiTestClient;
import com.noemmang.yoofinans.IntegrationTest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;

// API de simulaciones guardadas: guardar, listar, borrar solo las propias y nombre único
@IntegrationTest
class SavedSimulationApiIntegrationTest {

    private static final String PATH = "/api/simulations/saved";

    @Value("${local.server.port}") int port;

    private ApiTestClient api;

    @BeforeEach
    void setUp() {
        api = new ApiTestClient(port);
    }

    // Guarda con todo el reparto en el primer instrumento del catálogo
    private HttpResponse<String> save(String token, String name) throws Exception {
        String instrumentId = ApiTestClient.integerField(api.send("GET", "/api/instruments", null, null).body(), "id");
        String json = "{\"name\":\"" + name + "\",\"amount\":200,\"frequency\":\"MONTHLY\",\"from\":\"2026-01-01\","
                + "\"feeFixed\":0,\"feePercent\":0,\"weights\":[{\"instrumentId\":" + instrumentId + ",\"a\":100}]}";
        return api.send("POST", PATH, json, token);
    }

    @Test
    void savesListsAndDeletesOnlyOwnSimulations() throws Exception {
        String owner = api.registerAndLogin();
        String other = api.registerAndLogin();
        HttpResponse<String> created = save(owner, "Largo plazo");
        assertEquals(201, created.statusCode());
        String id = ApiTestClient.integerField(created.body(), "id");

        assertTrue(api.send("GET", PATH, null, owner).body().contains("Largo plazo"));
        assertEquals("[]", api.send("GET", PATH, null, other).body());
        assertEquals(404, api.send("DELETE", PATH + "/" + id, null, other).statusCode());
        assertEquals(204, api.send("DELETE", PATH + "/" + id, null, owner).statusCode());
        assertEquals("[]", api.send("GET", PATH, null, owner).body());
    }

    @Test
    void rejectsADuplicateNameIgnoringCase() throws Exception {
        String token = api.registerAndLogin();
        save(token, "Largo plazo");

        HttpResponse<String> response = save(token, "LARGO PLAZO");

        assertEquals(409, response.statusCode());
        assertEquals("{\"code\":\"SIMULATION_NAME_ALREADY_USED\"}", response.body());
    }
}
