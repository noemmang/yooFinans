package com.noemmang.yoofinans.simulation.application;

import com.noemmang.yoofinans.instruments.application.InstrumentRepository;
import com.noemmang.yoofinans.instruments.domain.InstrumentNotFoundException;
import com.noemmang.yoofinans.simulation.domain.SavedSimulation;
import com.noemmang.yoofinans.simulation.domain.SimulationException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Casos de uso de las simulaciones guardadas; el usuario sale siempre del token
@Service
@Transactional
public class SavedSimulationService {

    public static final int MAX_PER_USER = 10;

    private final SavedSimulationRepository simulations;
    private final InstrumentRepository instruments;

    public SavedSimulationService(SavedSimulationRepository simulations, InstrumentRepository instruments) {
        this.simulations = simulations;
        this.instruments = instruments;
    }

    // Guarda una configuración; lanza si se supera el límite o algún instrumento no existe
    public SavedSimulation save(SavedSimulation simulation) {
        if (simulations.countByUserId(simulation.userId()) >= MAX_PER_USER) {
            throw new SimulationException("SIMULATION_LIMIT_REACHED");
        }
        for (var weight : simulation.weights()) {
            if (instruments.findById(weight.instrumentId()).isEmpty()) {
                throw new InstrumentNotFoundException(weight.instrumentId());
            }
        }
        return simulations.save(simulation);
    }

    @Transactional(readOnly = true)
    public List<SavedSimulation> list(Long userId) {
        return simulations.findAllByUserId(userId);
    }

    public void delete(Long userId, Long id) {
        if (!simulations.delete(userId, id)) {
            throw new SimulationException("SIMULATION_NOT_FOUND");
        }
    }
}
