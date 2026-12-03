package com.noemmang.yoofinans.marketdata.adapter.in;

import com.noemmang.yoofinans.marketdata.application.PriceQueryService;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// API REST de lectura de la evolución de precios de un instrumento
@RestController
@RequestMapping("/api/instruments/{instrumentId}/prices")
public class PriceController {

    private final PriceQueryService priceQueryService;

    public PriceController(PriceQueryService priceQueryService) {
        this.priceQueryService = priceQueryService;
    }

    // GET /api/instruments/{instrumentId}/prices?from=yyyy-MM-dd&to=yyyy-MM-dd: cierres ordenados por fecha; 404 si el instrumento no existe
    @GetMapping
    public List<PriceResponse> list(@PathVariable Long instrumentId,
                                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return priceQueryService.getPrices(instrumentId, from, to).stream().map(PriceResponse::from).toList();
    }
}
