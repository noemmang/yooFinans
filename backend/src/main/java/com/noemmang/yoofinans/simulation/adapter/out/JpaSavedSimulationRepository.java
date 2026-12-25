package com.noemmang.yoofinans.simulation.adapter.out;

import com.noemmang.yoofinans.simulation.application.SavedSimulationRepository;
import com.noemmang.yoofinans.simulation.domain.SavedSimulation;
import com.noemmang.yoofinans.simulation.domain.SimulationException;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

// Implementa el puerto de simulaciones guardadas con JPA
@Repository
class JpaSavedSimulationRepository implements SavedSimulationRepository {

    // Índice único de la migración V19
    private static final String NAME_INDEX = "uq_saved_simulations_user_name";

    private final SpringDataSavedSimulationJpa jpa;

    JpaSavedSimulationRepository(SpringDataSavedSimulationJpa jpa) {
        this.jpa = jpa;
    }

    @Override
    public SavedSimulation save(SavedSimulation simulation) {
        try {
            return jpa.saveAndFlush(new SavedSimulationEntity(simulation)).toDomain();
        } catch (DataIntegrityViolationException e) {
            String message = e.getMostSpecificCause().getMessage();
            if (message != null && message.contains(NAME_INDEX)) {
                throw new SimulationException("SIMULATION_NAME_ALREADY_USED");
            }
            throw e;
        }
    }

    @Override
    public List<SavedSimulation> findAllByUserId(Long userId) {
        return jpa.findAllByUserIdOrderByIdAsc(userId).stream().map(SavedSimulationEntity::toDomain).toList();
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
}
