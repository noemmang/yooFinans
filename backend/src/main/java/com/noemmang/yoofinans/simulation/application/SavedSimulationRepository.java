package com.noemmang.yoofinans.simulation.application;

import com.noemmang.yoofinans.simulation.domain.SavedSimulation;
import java.util.List;

// Puerto de persistencia de las simulaciones guardadas
public interface SavedSimulationRepository {

    // Guarda y devuelve con id; lanza SIMULATION_NAME_ALREADY_USED si el usuario repite nombre
    SavedSimulation save(SavedSimulation simulation);

    // Simulaciones de un usuario, de la más antigua a la más reciente
    List<SavedSimulation> findAllByUserId(Long userId);

    long countByUserId(Long userId);

    // Borra solo si es de ese usuario; devuelve si borró algo
    boolean delete(Long userId, Long id);
}
