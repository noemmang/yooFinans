package com.noemmang.yoofinans.marketdata.adapter.out;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.noemmang.yoofinans.marketdata.application.PriceProvider;
import com.noemmang.yoofinans.marketdata.domain.DailyClose;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

// Adaptador de EODHD: fondos europeos por ISIN y ETF de Xetra por ticker (plan gratuito: 20 llamadas al día y 1 año)
@Component
@Profile("ingestion")
class EodhdPriceProvider implements PriceProvider {

    // Código MIC que significa "sin mercado": así están en el catálogo los fondos no cotizados
    private static final String NO_MARKET = "XXXX";

    private static final String XETRA_MARKET = "XETR";

    private final RestClient restClient;
    private final String apiKey;

    EodhdPriceProvider(@Value("${yoofinans.marketdata.eodhd.base-url}") String baseUrl,
                       @Value("${yoofinans.marketdata.eodhd.api-key}") String apiKey) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
        this.apiKey = apiKey;
    }

    // Una fecha de la serie; en un fondo el cierre es su valor liquidativo
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Bar(LocalDate date, BigDecimal close) {
    }

    @Override
    public boolean supports(String exchangeMic) {
        return NO_MARKET.equals(exchangeMic);
    }

    @Override
    public String sourceName() {
        return "EODHD";
    }

    // Devuelve el último año de cierres (en un fondo, el ticker es su ISIN); sin datos, lanza excepción
    @Override
    public List<DailyClose> fetchDailyCloses(String ticker, String exchangeMic) {
        String suffix = XETRA_MARKET.equals(exchangeMic) ? ".XETRA" : ".EUFUND";
        Bar[] bars;
        try {
            bars = restClient.get()
                    .uri(uri -> uri.path("/api/eod/{symbol}")
                            .queryParam("fmt", "json")
                            .queryParam("from", LocalDate.now().minusYears(1))
                            .queryParam("api_token", apiKey)
                            .build(ticker + suffix))
                    .retrieve()
                    .body(Bar[].class);
        } catch (RestClientException e) {
            // Sin la causa a propósito: su mensaje incluiría la URL con la clave
            throw new IllegalStateException("Fallo de red o respuesta inválida de EODHD para " + ticker);
        }
        if (bars == null || bars.length == 0) {
            throw new IllegalStateException("EODHD sin datos para " + ticker);
        }
        return Arrays.stream(bars).map(bar -> new DailyClose(bar.date(), bar.close())).toList();
    }
}
