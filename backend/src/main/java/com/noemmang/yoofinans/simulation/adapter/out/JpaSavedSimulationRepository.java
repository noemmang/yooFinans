package com.noemmang.yoofinans.simulation.adapter.out;

import com.noemmang.yoofinans.simulation.application.SavedSimulationRepository;
import com.noemmang.yoofinans.simulation.domain.SavedSimulation;
import com.noemmang.yoofinans.simulation.domain.SimulationException;
import java.util.List;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

// Implementa el puerto de simulaciones guardadas con JPA
@Repository
class JpaSavedSimulationRepository implements SavedSimulationRepository {

    // Índice único de la migración V25
    private static final String NAME_INDEX = "uq_saved_simulations_user_name";

    // Formato propio de lo guardado, independiente de la configuración de la API
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final SpringDataSavedSimulationJpa jpa;

    JpaSavedSimulationRepository(SpringDataSavedSimulationJpa jpa) {
        this.jpa = jpa;
    }

    @Override
    public SavedSimulation save(SavedSimulation simulation) {
        try {
            return toDomain(jpa.saveAndFlush(new SavedSimulationEntity(simulation.userId(), simulation.name(),
                    simulation.input().type(), JSON.writeValueAsString(simulation.input()))));
        } catch (DataIntegrityViolationException e) {
            throw translate(e);
        }
    }

    @Override
    public Optional<SavedSimulation> findByIdAndUserId(Long id, Long userId) {
        return jpa.findByIdAndUserId(id, userId).map(JpaSavedSimulationRepository::toDomain);
    }

    // Cambia la fila y fuerza el UPDATE para detectar aquí un nombre repetido
    @Override
    public void rename(SavedSimulation simulation) {
        try {
            jpa.findByIdAndUserId(simulation.id(), simulation.userId()).ifPresent(row -> {
                row.rename(simulation.name());
                jpa.saveAndFlush(row);
            });
        } catch (DataIntegrityViolationException e) {
            throw translate(e);
        }
    }

    // Convierte el duplicado de nombre en su código de error; cualquier otro error se devuelve tal cual
    private static RuntimeException translate(DataIntegrityViolationException e) {
        String message = e.getMostSpecificCause().getMessage();
        return message != null && message.contains(NAME_INDEX) ? new SimulationException("SIMULATION_NAME_ALREADY_USED") : e;
    }

    @Override
    public List<SavedSimulation> findAllByUserId(Long userId) {
        return jpa.findAllByUserIdOrderByIdAsc(userId).stream().map(JpaSavedSimulationRepository::toDomain).toList();
    }

    @Override
    public long countByUserId(Long userId) {
        return jpa.countByUserId(userId);
    }

    @Override
    public boolean delete(Long userId, Long id) {
        var found = jpa.findByIdAndUserId(id, userId);
        found.ifPresent(jpa::delete);
        return found.isPresent();
    }

    // El tipo dice en qué clase se lee el JSON
    private static SavedSimulation toDomain(SavedSimulationEntity row) {
        return new SavedSimulation(row.getId(), row.getUserId(), row.getName(),
                JSON.readValue(row.getInput(), row.getSimulationType().inputClass()));
    }
}
