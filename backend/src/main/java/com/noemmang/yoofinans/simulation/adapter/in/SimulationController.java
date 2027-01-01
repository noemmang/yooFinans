package com.noemmang.yoofinans.simulation.adapter.in;

import com.noemmang.yoofinans.shared.ErrorResponse;
import com.noemmang.yoofinans.simulation.application.SimulationService;
import com.noemmang.yoofinans.simulation.domain.SavedSimulation;
import com.noemmang.yoofinans.simulation.domain.SimulationException;
import com.noemmang.yoofinans.simulation.domain.SimulationResult;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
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
import org.springframework.web.bind.annotation.PutMapping;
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

    public SimulationController(SimulationService service) {
        this.service = service;
    }

    // POST /api/simulations/calculate: calcula desde hoy sin guardar
    @PostMapping("/calculate")
    public SimulationResult calculate(@RequestBody SimulationRequest request) {
        return service.calculate(request.input(), LocalDate.now());
    }

    // GET /api/simulations: las guardadas del usuario con su resultado de hoy
    @GetMapping
    public List<SavedSimulationResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return service.list(userId(jwt)).stream().map(this::response).toList();
    }

    // POST /api/simulations: guarda con un nombre y devuelve 201
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SavedSimulationResponse save(@AuthenticationPrincipal Jwt jwt,
                                        @Valid @RequestBody SaveSimulationRequest request) {
        var simulation = new SavedSimulation(null, userId(jwt), request.name(), request.simulation().input());
        return response(service.save(simulation));
    }

    // PUT /api/simulations/{id}/name: cambia el nombre; 404 si no es del usuario y 409 si ya lo usa otra suya
    @PutMapping("/{id}/name")
    public SavedSimulationResponse rename(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                          @Valid @RequestBody RenameSimulationRequest request) {
        return response(service.rename(userId(jwt), id, request.name()));
    }

    // DELETE /api/simulations/{id}: 204; 404 si no existe o es de otro
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        service.delete(userId(jwt), id);
    }

    private SavedSimulationResponse response(SavedSimulation saved) {
        return SavedSimulationResponse.from(saved, service.calculate(saved.input(), LocalDate.now()));
    }

    private static Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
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
