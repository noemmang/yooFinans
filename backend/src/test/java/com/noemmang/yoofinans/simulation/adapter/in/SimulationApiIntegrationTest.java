package com.noemmang.yoofinans.simulation.adapter.in;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.noemmang.yoofinans.ApiTestClient;
import com.noemmang.yoofinans.IntegrationTest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;

// API de simulaciones: calcular, guardar y releer cada tipo, borrar solo las propias y nombre único
@IntegrationTest
class SimulationApiIntegrationTest {

    private static final String PATH = "/api/simulations";

    private static final String COMPOUND = "{\"compound\":{\"initial\":1000,\"contribution\":0,"
            + "\"frequency\":\"MONTHLY\",\"annualRate\":12,\"years\":1}}";

    @Value("${local.server.port}") int port;

    private ApiTestClient api;

    @BeforeEach
    void setUp() {
        api = new ApiTestClient(port);
    }

    private HttpResponse<String> save(String token, String name, String simulation) throws Exception {
        return api.send("POST", PATH, "{\"name\":\"" + name + "\",\"simulation\":" + simulation + "}", token);
    }

    @Test
    void calculatesWithoutSaving() throws Exception {
        String token = api.registerAndLogin();

        HttpResponse<String> response = api.send("POST", PATH + "/calculate", COMPOUND, token);

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("1126.83"));
        assertEquals("[]", api.send("GET", PATH, null, token).body());
    }

    @Test
    void savesAndReadsBackEveryType() throws Exception {
        String token = api.registerAndLogin();
        String retirement = "{\"retirement\":{\"currentAge\":30,\"retirementAge\":65,\"savings\":0,\"monthly\":200,"
                + "\"annualRate\":6,\"inflation\":2,\"withdrawalRate\":4,\"monthlyIncome\":1500}}";
        String home = "{\"home\":{\"price\":200000,\"taxPercent\":10,\"savings\":0,\"monthlySaving\":800,"
                + "\"savingRate\":0,\"mortgageRate\":3,\"mortgageYears\":30}}";
        String goal = "{\"goal\":{\"targetAmount\":1200,\"planA\":{\"initial\":0,\"monthly\":100,\"annualRate\":0},"
                + "\"planB\":{\"initial\":0,\"monthly\":200,\"annualRate\":0}}}";

        assertEquals(201, save(token, "a", retirement).statusCode());
        assertEquals(201, save(token, "b", COMPOUND).statusCode());
        assertEquals(201, save(token, "c", home).statusCode());
        assertEquals(201, save(token, "d", goal).statusCode());

        String list = api.send("GET", PATH, null, token).body();
        for (String type : new String[] {"RETIREMENT", "COMPOUND", "HOME", "GOAL"}) {
            assertTrue(list.contains(type));
        }
    }

    @Test
    void rejectsInvalidData() throws Exception {
        String token = api.registerAndLogin();

        assertEquals(400, api.send("POST", PATH + "/calculate", "{}", token).statusCode());
        assertEquals(400, api.send("POST", PATH + "/calculate", "{\"compound\":{}}", token).statusCode());
    }

    @Test
    void deletesOnlyOwnSimulationsAndRejectsADuplicateName() throws Exception {
        String owner = api.registerAndLogin();
        String other = api.registerAndLogin();
        String id = ApiTestClient.integerField(save(owner, "Largo plazo", COMPOUND).body(), "id");

        assertEquals("{\"code\":\"SIMULATION_NAME_ALREADY_USED\"}", save(owner, "LARGO PLAZO", COMPOUND).body());
        assertEquals(404, api.send("DELETE", PATH + "/" + id, null, other).statusCode());
        assertEquals(204, api.send("DELETE", PATH + "/" + id, null, owner).statusCode());
    }

    @Test
    void renamesOnlyOwnSimulationsAndRejectsARepeatedName() throws Exception {
        String owner = api.registerAndLogin();
        String other = api.registerAndLogin();
        String id = ApiTestClient.integerField(save(owner, "Primera", COMPOUND).body(), "id");
        save(owner, "Segunda", COMPOUND);
        String path = PATH + "/" + id + "/name";

        assertEquals(404, api.send("PUT", path, "{\"name\":\"Ajena\"}", other).statusCode());
        assertEquals(400, api.send("PUT", path, "{\"name\":\" \"}", owner).statusCode());
        assertEquals(200, api.send("PUT", path, "{\"name\":\"Nueva\"}", owner).statusCode());
        assertTrue(api.send("GET", PATH, null, owner).body().contains("\"name\":\"Nueva\""));
        assertEquals(409, api.send("PUT", path, "{\"name\":\"SEGUNDA\"}", owner).statusCode());
    }
}
