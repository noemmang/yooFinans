package com.noemmang.yoofinans.simulation.adapter.in;

import com.noemmang.yoofinans.portfolio.domain.FeeSchedule;
import com.noemmang.yoofinans.shared.ErrorResponse;
import com.noemmang.yoofinans.simulation.application.SimulationService;
import com.noemmang.yoofinans.simulation.domain.SimulationCalculator;
import com.noemmang.yoofinans.simulation.domain.SimulationException;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// API de simulaciones (exige token como el resto de rutas protegidas)
@RestController
@RequestMapping("/api/simulations")
@Profile("!ingestion")
public class SimulationController {

    private final SimulationService service;

    public SimulationController(SimulationService service) {
        this.service = service;
    }

    // Simula aportaciones periódicas; rechaza instrumentos repetidos
    @PostMapping("/periodic")
    public SimulationCalculator.Result periodic(@Valid @RequestBody SimulationRequest request) {
        Map<Long, BigDecimal> percents = new LinkedHashMap<>();
        for (var allocation : request.allocations()) {
            if (percents.put(allocation.instrumentId(), allocation.percent()) != null) {
                throw new SimulationException("INVALID_SIMULATION");
            }
        }
        var fee = new FeeSchedule(request.feeFixed(), request.feePercent(), BigDecimal.ZERO, BigDecimal.ZERO);
        return service.simulate(request.amount(), request.frequency(), percents, fee, request.from(),
                request.to() == null ? LocalDate.now() : request.to());
    }

    // 400 si la petición no tiene sentido y 409 si los datos guardados no permiten calcular
    @ExceptionHandler(SimulationException.class)
    public ResponseEntity<ErrorResponse> handleSimulation(SimulationException e) {
        HttpStatus status = "INVALID_SIMULATION".equals(e.getMessage()) ? HttpStatus.BAD_REQUEST : HttpStatus.CONFLICT;
        return ResponseEntity.status(status).body(new ErrorResponse(e.getMessage()));
    }
}
