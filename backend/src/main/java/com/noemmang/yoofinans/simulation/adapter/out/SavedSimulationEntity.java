package com.noemmang.yoofinans.simulation.adapter.out;

import com.noemmang.yoofinans.simulation.domain.SimulationType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

// Fila de saved_simulations; los datos van como JSON porque cambian según el tipo
@Entity
@Table(name = "saved_simulations")
public class SavedSimulationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "name", nullable = false, length = 50)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "simulation_type", nullable = false, length = 20)
    private SimulationType simulationType;

    @Column(name = "input", nullable = false, length = 2000)
    private String input;

    protected SavedSimulationEntity() {
    }

    SavedSimulationEntity(Long userId, String name, SimulationType simulationType, String input) {
        this.userId = userId;
        this.name = name;
        this.simulationType = simulationType;
        this.input = input;
    }

    void rename(String newName) {
        this.name = newName;
    }

    Long getId() {
        return id;
    }

    Long getUserId() {
        return userId;
    }

    String getName() {
        return name;
    }

    SimulationType getSimulationType() {
        return simulationType;
    }

    String getInput() {
        return input;
    }
}
