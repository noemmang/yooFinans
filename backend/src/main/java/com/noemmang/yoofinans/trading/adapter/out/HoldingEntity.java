package com.noemmang.yoofinans.trading.adapter.out;

import com.noemmang.yoofinans.trading.domain.Holding;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

// Fila de la tabla holdings; es la entidad JPA, distinta del Holding de dominio
@Entity
@Table(name = "holdings")
public class HoldingEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "portfolio_id", nullable = false)
    private Long portfolioId;

    @Column(name = "instrument_id", nullable = false)
    private Long instrumentId;

    @Column(name = "shares", nullable = false, precision = 19, scale = 6)
    private BigDecimal shares;

    // Constructor sin argumentos que exige JPA
    protected HoldingEntity() {
    }

    // Crea la entidad a partir de una posición de dominio; con id (posición ya guardada) Spring Data la actualiza y sin id la inserta
    public HoldingEntity(Holding holding) {
        this.id = holding.id();
        this.portfolioId = holding.portfolioId();
        this.instrumentId = holding.instrumentId();
        this.shares = holding.shares();
    }

    // Convierte la fila en una posición de dominio
    public Holding toDomain() {
        return new Holding(id, portfolioId, instrumentId, shares);
    }
}
