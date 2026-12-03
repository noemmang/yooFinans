package com.noemmang.yoofinans.instruments.adapter.in;

import com.noemmang.yoofinans.instruments.application.InstrumentQueryService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// API REST de lectura del catálogo de instrumentos
@RestController
@RequestMapping("/api/instruments")
public class InstrumentController {

    private final InstrumentQueryService instrumentQueryService;

    public InstrumentController(InstrumentQueryService instrumentQueryService) {
        this.instrumentQueryService = instrumentQueryService;
    }

    // GET /api/instruments: devuelve todos los instrumentos
    @GetMapping
    public List<InstrumentResponse> list() {
        return instrumentQueryService.listInstruments().stream().map(InstrumentResponse::from).toList();
    }

    // GET /api/instruments/{id}: devuelve un instrumento o 404 si no existe
    @GetMapping("/{id}")
    public InstrumentResponse get(@PathVariable Long id) {
        return InstrumentResponse.from(instrumentQueryService.getInstrument(id));
    }
}