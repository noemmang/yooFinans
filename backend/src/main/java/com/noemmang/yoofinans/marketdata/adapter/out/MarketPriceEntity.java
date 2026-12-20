package com.noemmang.yoofinans.marketdata.adapter.out;

import com.noemmang.yoofinans.marketdata.domain.MarketPrice;
import com.noemmang.yoofinans.marketdata.domain.ValidationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

// Fila de la tabla market_prices; es la entidad JPA, distinta del MarketPrice de dominio
@Entity
@Table(name = "market_prices")
public class MarketPriceEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "instrument_id", nullable = false)
    private Long instrumentId;

    @Column(name = "price_date", nullable = false)
    private LocalDate priceDate;

    @Column(name = "close_price", nullable = false, precision = 19, scale = 6)
    private BigDecimal closePrice;

    // char(3) en la base de datos: se indica el tipo CHAR para que validate lo acepte
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Column(name = "source", nullable = false, length = 50)
    private String source;

    @Enumerated(EnumType.STRING)
    @Column(name = "validation_status", nullable = false, length = 20)
    private ValidationStatus validationStatus;

    // Fecha de descarga: la rellena Hibernate al insertar y no cambia nunca
    @CreationTimestamp
    @Column(name = "downloaded_at", nullable = false, updatable = false)
    private Instant downloadedAt;

    // Fecha en que una corrección de la fuente sustituyó este precio; null mientras sea el vigente
    @Column(name = "superseded_at")
    private Instant supersededAt;

    // Constructor sin argumentos que exige JPA
    protected MarketPriceEntity() {
    }

    // Crea la entidad a partir de un precio de dominio
    public MarketPriceEntity(MarketPrice price) {
        this.instrumentId = price.instrumentId();
        this.priceDate = price.priceDate();
        this.closePrice = price.closePrice();
        this.currency = price.currency();
        this.source = price.source();
        this.validationStatus = price.validationStatus();
    }

    // Convierte la fila en un precio de dominio
    public MarketPrice toDomain() {
        return new MarketPrice(instrumentId, priceDate, closePrice, currency, source, validationStatus);
    }

    public LocalDate getPriceDate() { return priceDate; }
    public BigDecimal getClosePrice() { return closePrice; }
}
