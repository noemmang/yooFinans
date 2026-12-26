package com.noemmang.yoofinans.instruments.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalTime;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

// Instrumento del catálogo (ETF o fondo en una bolsa concreta); una sola clase hace de dominio y de entidad JPA
@Entity
@Table(name = "instruments")
public class Instrument {

    // Identificador autogenerado por la base de datos (identity)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, length = 200)
    private String name;

    // char(12) en la base de datos: se indica el tipo CHAR para que validate lo acepte
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "isin", nullable = false, length = 12)
    private String isin;

    @Column(name = "ticker", nullable = false, length = 20)
    private String ticker;

    // Se guarda el nombre del enum (ETF, FUND), nunca su posición
    @Enumerated(EnumType.STRING)
    @Column(name = "instrument_type", nullable = false, length = 20)
    private InstrumentType instrumentType;

    // Índice que replica; opcional
    @Column(name = "tracked_index", length = 100)
    private String trackedIndex;

    // Código MIC de la bolsa, char(4)
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "exchange_mic", nullable = false, length = 4)
    private String exchangeMic;

    // Divisa ISO 4217, char(3)
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Column(name = "issuer", nullable = false, length = 100)
    private String issuer;

    // Hora límite de las órdenes, en hora de Irlanda; solo la tienen los fondos
    @Column(name = "order_cutoff")
    private LocalTime orderCutoff;

    // Fuente de precios fijada para este instrumento; sin valor, se elige por la bolsa
    @Column(name = "price_source", length = 20)
    private String priceSource;

    // Fecha de alta: la rellena Hibernate al insertar y no cambia nunca
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    // Constructor vacío que exige JPA; no se usa desde el código de negocio
    protected Instrument() {
    }

    // Crea un instrumento nuevo con todos sus datos descriptivos; id y createdAt los rellena la persistencia
    public Instrument(String name, String isin, String ticker, InstrumentType instrumentType,
                      String trackedIndex, String exchangeMic, String currency, String issuer) {
        this.name = name;
        this.isin = isin;
        this.ticker = ticker;
        this.instrumentType = instrumentType;
        this.trackedIndex = trackedIndex;
        this.exchangeMic = exchangeMic;
        this.currency = currency;
        this.issuer = issuer;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getIsin() { return isin; }
    public String getTicker() { return ticker; }
    public InstrumentType getInstrumentType() { return instrumentType; }
    public String getTrackedIndex() { return trackedIndex; }
    public String getExchangeMic() { return exchangeMic; }
    public String getCurrency() { return currency; }
    public String getIssuer() { return issuer; }
    public LocalTime getOrderCutoff() { return orderCutoff; }
    public String getPriceSource() { return priceSource; }
    public Instant getCreatedAt() { return createdAt; }
}