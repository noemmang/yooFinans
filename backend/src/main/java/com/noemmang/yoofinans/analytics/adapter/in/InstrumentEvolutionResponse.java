package com.noemmang.yoofinans.analytics.adapter.in;

import com.noemmang.yoofinans.analytics.application.AnalyticsService.NamedEvolution;
import com.noemmang.yoofinans.analytics.domain.InstrumentEvolution;
import java.util.List;

// Evolución de un instrumento de la cartera para la API
public record InstrumentEvolutionResponse(Long instrumentId, String ticker, String name,
                                          List<InstrumentEvolution.Point> points) {

    static InstrumentEvolutionResponse from(NamedEvolution e) {
        return new InstrumentEvolutionResponse(e.evolution().instrumentId(), e.ticker(), e.name(),
                e.evolution().points());
    }
}
