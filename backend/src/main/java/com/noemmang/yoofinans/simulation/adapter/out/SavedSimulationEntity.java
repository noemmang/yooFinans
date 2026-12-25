package com.noemmang.yoofinans.simulation.adapter.out;

import com.noemmang.yoofinans.simulation.domain.ContributionFrequency;
import com.noemmang.yoofinans.simulation.domain.SavedSimulation;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Fila de saved_simulations con sus porcentajes; created_at lo pone la base de datos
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

    @Column(name = "amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "frequency", nullable = false, length = 10)
    private ContributionFrequency frequency;

    @Column(name = "from_date", nullable = false)
    private LocalDate fromDate;

    @Column(name = "to_date")
    private LocalDate toDate;

    @Column(name = "fee_fixed", nullable = false, precision = 19, scale = 2)
    private BigDecimal feeFixed;

    @Column(name = "fee_percent", nullable = false, precision = 7, scale = 4)
    private BigDecimal feePercent;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "saved_simulation_weights", joinColumns = @JoinColumn(name = "simulation_id"))
    private List<WeightRow> weights = new ArrayList<>();

    protected SavedSimulationEntity() {
    }

    SavedSimulationEntity(SavedSimulation s) {
        this.userId = s.userId();
        this.name = s.name();
        this.amount = s.amount();
        this.frequency = s.frequency();
        this.fromDate = s.from();
        this.toDate = s.to();
        this.feeFixed = s.feeFixed();
        this.feePercent = s.feePercent();
        s.weights().forEach(w -> weights.add(new WeightRow(w)));
    }

    SavedSimulation toDomain() {
        return new SavedSimulation(id, userId, name, amount, frequency, fromDate, toDate, feeFixed, feePercent,
                weights.stream().map(WeightRow::toDomain).toList());
    }

    // Fila de saved_simulation_weights
    @Embeddable
    static class WeightRow {

        @Column(name = "instrument_id", nullable = false)
        private Long instrumentId;

        @Column(name = "percent_a", precision = 5, scale = 2)
        private BigDecimal percentA;

        @Column(name = "percent_b", precision = 5, scale = 2)
        private BigDecimal percentB;

        protected WeightRow() {
        }

        WeightRow(SavedSimulation.Weight weight) {
            this.instrumentId = weight.instrumentId();
            this.percentA = weight.a();
            this.percentB = weight.b();
        }

        SavedSimulation.Weight toDomain() {
            return new SavedSimulation.Weight(instrumentId, percentA, percentB);
        }
    }
}
