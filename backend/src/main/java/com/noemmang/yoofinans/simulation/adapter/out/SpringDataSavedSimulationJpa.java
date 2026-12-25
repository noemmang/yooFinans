package com.noemmang.yoofinans.simulation.adapter.out;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

// Repositorio Spring Data de la tabla saved_simulations
interface SpringDataSavedSimulationJpa extends JpaRepository<SavedSimulationEntity, Long> {

    List<SavedSimulationEntity> findAllByUserIdOrderByIdAsc(Long userId);

    Optional<SavedSimulationEntity> findByIdAndUserId(Long id, Long userId);

    long countByUserId(Long userId);
}
