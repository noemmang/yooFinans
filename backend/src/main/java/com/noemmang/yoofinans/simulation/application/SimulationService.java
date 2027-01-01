package com.noemmang.yoofinans.simulation.application;

import com.noemmang.yoofinans.simulation.domain.SavedSimulation;
import com.noemmang.yoofinans.simulation.domain.SimulationException;
import com.noemmang.yoofinans.simulation.domain.SimulationInput;
import com.noemmang.yoofinans.simulation.domain.SimulationResult;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Casos de uso de simulación: calcular y guardar; el usuario sale siempre del token
@Service
@Transactional
public class SimulationService {

    public static final int MAX_PER_USER = 10;

    private final SavedSimulationRepository simulations;

    public SimulationService(SavedSimulationRepository simulations) {
        this.simulations = simulations;
    }

    // Valida y calcula desde la fecha dada, sin guardar nada
    @Transactional(readOnly = true)
    public SimulationResult calculate(SimulationInput input, LocalDate today) {
        input.validate();
        return input.calculate(today);
    }

    // Guarda si los datos son válidos y no se supera el límite
    public SavedSimulation save(SavedSimulation simulation) {
        simulation.input().validate();
        if (simulations.countByUserId(simulation.userId()) >= MAX_PER_USER) {
            throw new SimulationException("SIMULATION_LIMIT_REACHED");
        }
        return simulations.save(simulation);
    }

    @Transactional(readOnly = true)
    public List<SavedSimulation> list(Long userId) {
        return simulations.findAllByUserId(userId);
    }

    // Cambia el nombre de una guardada del usuario, con las mismas reglas que al guardarla
    public SavedSimulation rename(Long userId, Long id, String name) {
        SavedSimulation saved = simulations.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new SimulationException("SIMULATION_NOT_FOUND"));
        SavedSimulation renamed = new SavedSimulation(id, userId, name, saved.input());
        simulations.rename(renamed);
        return renamed;
    }

    public void delete(Long userId, Long id) {
        if (!simulations.delete(userId, id)) {
            throw new SimulationException("SIMULATION_NOT_FOUND");
        }
    }
}
