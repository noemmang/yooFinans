package com.noemmang.yoofinans.simulation.adapter.in;

import com.noemmang.yoofinans.portfolio.domain.FeeSchedule;
import com.noemmang.yoofinans.shared.ErrorResponse;
import com.noemmang.yoofinans.simulation.application.SavedSimulationService;
import com.noemmang.yoofinans.simulation.application.SimulationService;
import com.noemmang.yoofinans.simulation.domain.SimulationCalculator;
import com.noemmang.yoofinans.simulation.domain.SimulationException;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// API de simulaciones (exige token como el resto de rutas protegidas)
@RestController
@RequestMapping("/api/simulations")
@Profile("!ingestion")
public class SimulationController {

    private final SimulationService service;

    private final SavedSimulationService saved;

    public SimulationController(SimulationService service, SavedSimulationService saved) {
        this.service = service;
        this.saved = saved;
    }

    // GET /api/simulations/saved: simulaciones guardadas del usuario
    @GetMapping("/saved")
    public List<SavedSimulationResponse> listSaved(@AuthenticationPrincipal Jwt jwt) {
        return saved.list(userId(jwt)).stream().map(SavedSimulationResponse::from).toList();
    }

    // POST /api/simulations/saved: guarda la configuración con un nombre y devuelve 201
    @PostMapping("/saved")
    @ResponseStatus(HttpStatus.CREATED)
    public SavedSimulationResponse save(@AuthenticationPrincipal Jwt jwt,
                                        @Valid @RequestBody SaveSimulationRequest request) {
        return SavedSimulationResponse.from(saved.save(request.toDomain(userId(jwt))));
    }

    // DELETE /api/simulations/saved/{id}: 204; 404 si no existe o es de otro
    @DeleteMapping("/saved/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSaved(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        saved.delete(userId(jwt), id);
    }

    private static Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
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

    // 400 si la petición no tiene sentido, 404 si la guardada no existe y 409 en el resto
    @ExceptionHandler(SimulationException.class)
    public ResponseEntity<ErrorResponse> handleSimulation(SimulationException e) {
        HttpStatus status = switch (e.getMessage()) {
            case "INVALID_SIMULATION" -> HttpStatus.BAD_REQUEST;
            case "SIMULATION_NOT_FOUND" -> HttpStatus.NOT_FOUND;
            default -> HttpStatus.CONFLICT;
        };
        return ResponseEntity.status(status).body(new ErrorResponse(e.getMessage()));
    }
}
