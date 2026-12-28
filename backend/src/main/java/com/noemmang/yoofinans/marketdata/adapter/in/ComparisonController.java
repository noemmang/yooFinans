package com.noemmang.yoofinans.marketdata.adapter.in;

import com.noemmang.yoofinans.marketdata.application.PriceComparisonService;
import com.noemmang.yoofinans.marketdata.domain.PriceComparison;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// API pública de la comparación histórica
@RestController
public class ComparisonController {

    private final PriceComparisonService priceComparisonService;

    public ComparisonController(PriceComparisonService priceComparisonService) {
        this.priceComparisonService = priceComparisonService;
    }

    // GET /api/instruments/compare?ids=1,2: variación en % de cada uno en el periodo común
    @GetMapping("/api/instruments/compare")
    public PriceComparison compare(@RequestParam List<Long> ids) {
        return priceComparisonService.compare(ids);
    }
}
