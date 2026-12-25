package com.noemmang.yoofinans.marketdata.adapter.out;

import com.noemmang.yoofinans.marketdata.application.PriceProvider;
import com.noemmang.yoofinans.marketdata.domain.DailyClose;
import java.time.LocalDate;
import java.util.concurrent.TimeUnit;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

// Adaptador de Alpha Vantage: cierres diarios sin ajustar (últimas 100 sesiones con la clave gratuita); solo en el perfil ingestion
@Component
@Profile("ingestion")
class AlphaVantagePriceProvider implements PriceProvider {

    // Sufijo que Alpha Vantage usa para cada bolsa (código MIC); verificado con SXR8.DEX y EUNL.DEX
    private static final Map<String, String> SUFFIX_BY_MIC = Map.of("XETR", "DEX");

    // El plan gratuito admite 1 petición por segundo; se cuenta desde el final de la anterior y con margen
    private static final long MIN_NANOS_BETWEEN_REQUESTS = TimeUnit.MILLISECONDS.toNanos(1500);

    private final RestClient restClient;
    private final String apiKey;
    private long lastRequestNanos = 0;

    AlphaVantagePriceProvider(@Value("${yoofinans.marketdata.alphavantage.base-url}") String baseUrl,
                              @Value("${yoofinans.marketdata.alphavantage.api-key}") String apiKey) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
        this.apiKey = apiKey;
    }

    @Override
    public boolean supports(String exchangeMic) {
        return SUFFIX_BY_MIC.containsKey(exchangeMic);
    }

    @Override
    public String sourceName() {
        return "ALPHA_VANTAGE";
    }

    // Pide la serie diaria compacta y la convierte a DailyClose; sin serie, lanza con el mensaje de la fuente
    @Override
    public synchronized List<DailyClose> fetchDailyCloses(String ticker, String exchangeMic) {
        String suffix = SUFFIX_BY_MIC.get(exchangeMic);
        if (suffix == null) {
            throw new IllegalArgumentException("Bolsa no soportada por Alpha Vantage: " + exchangeMic);
        }
        waitForRateLimit();
        AlphaVantageResponse response;
        try {
            response = restClient.get()
                    .uri(uri -> uri.path("/query")
                            .queryParam("function", "TIME_SERIES_DAILY")
                            .queryParam("symbol", ticker + "." + suffix)
                            .queryParam("outputsize", "compact")
                            .queryParam("apikey", apiKey)
                            .build())
                    .retrieve()
                    .body(AlphaVantageResponse.class);
        } catch (RestClientException e) {
            // Sin la causa a propósito: su mensaje incluiría la URL con la clave
            throw new IllegalStateException("Fallo de red o respuesta inválida de Alpha Vantage para " + ticker);
        } finally {
            // El reloj del límite arranca al terminar la petición, no al empezarla
            lastRequestNanos = System.nanoTime();
        }
        if (response == null || response.series() == null || response.series().isEmpty()) {
            String reason = response == null ? "respuesta vacía" : firstNonNull(response.information(),
                    response.note(), response.errorMessage(), "sin serie diaria");
            throw new IllegalStateException("Alpha Vantage sin datos para " + ticker + ": " + reason);
        }
        return response.series().entrySet().stream()
                .map(entry -> new DailyClose(LocalDate.parse(entry.getKey()), entry.getValue().close()))
                .toList();
    }

    // Espera, si hace falta, para no superar el límite de peticiones por segundo de la fuente
    private void waitForRateLimit() {
        if (lastRequestNanos != 0) {
            long remaining = MIN_NANOS_BETWEEN_REQUESTS - (System.nanoTime() - lastRequestNanos);
            if (remaining > 0) {
                try {
                    TimeUnit.NANOSECONDS.sleep(remaining);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("Ingestión interrumpida");
                }
            }
        }
    }

    // Devuelve el primer texto no nulo de la lista
    private static String firstNonNull(String... values) {
        for (String value : values) {
            if (value != null) {
                return value;
            }
        }
        return null;
    }
}
