package com.noemmang.yoofinans.marketdata.adapter.out;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.util.Map;

// Respuesta de TIME_SERIES_DAILY: la serie por fecha o, si falla, un mensaje en Information, Note o Error Message
@JsonIgnoreProperties(ignoreUnknown = true)
public record AlphaVantageResponse(
        @JsonProperty("Time Series (Daily)") Map<String, Bar> series,
        @JsonProperty("Information") String information,
        @JsonProperty("Note") String note,
        @JsonProperty("Error Message") String errorMessage) {

    // Una sesión; solo interesa el cierre
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Bar(@JsonProperty("4. close") BigDecimal close) {
    }
}
