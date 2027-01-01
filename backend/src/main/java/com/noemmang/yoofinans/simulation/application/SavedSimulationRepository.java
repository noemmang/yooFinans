package com.noemmang.yoofinans.simulation.application;

import com.noemmang.yoofinans.simulation.domain.SavedSimulation;
import java.util.List;
import java.util.Optional;

// Puerto de persistencia de las simulaciones guardadas
public interface SavedSimulationRepository {

    // Guarda y devuelve con id; lanza SIMULATION_NAME_ALREADY_USED si el usuario repite nombre
    SavedSimulation save(SavedSimulation simulation);

    // Simulaciones de un usuario, de la más antigua a la más reciente
    List<SavedSimulation> findAllByUserId(Long userId);

    long countByUserId(Long userId);

    // Busca una simulación solo si es de ese usuario
    Optional<SavedSimulation> findByIdAndUserId(Long id, Long userId);

    // Guarda el nombre nuevo de una existente; lanza SIMULATION_NAME_ALREADY_USED si el usuario ya lo usa
    void rename(SavedSimulation simulation);

    // Borra solo si es de ese usuario; devuelve si borró algo
    boolean delete(Long userId, Long id);
}
