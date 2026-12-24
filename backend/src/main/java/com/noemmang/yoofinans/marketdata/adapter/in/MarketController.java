package com.noemmang.yoofinans.marketdata.adapter.in;

import com.noemmang.yoofinans.marketdata.application.MarketOverviewService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// API pública del listado de mercado
@RestController
public class MarketController {

    private final MarketOverviewService marketOverviewService;

    public MarketController(MarketOverviewService marketOverviewService) {
        this.marketOverviewService = marketOverviewService;
    }

    // GET /api/instruments/market: todos los instrumentos con su último cierre y variaciones
    @GetMapping("/api/instruments/market")
    public List<MarketInstrumentResponse> list() {
        return marketOverviewService.overview().stream().map(MarketInstrumentResponse::from).toList();
    }
}
