package com.noemmang.yoofinans.trading.adapter.out;

import com.noemmang.yoofinans.trading.domain.Transaction;
import com.noemmang.yoofinans.trading.domain.TransactionType;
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

// Fila de la tabla transactions; es la entidad JPA, distinta de la Transaction de dominio, y no tiene setters: una operación guardada no cambia
@Entity
@Table(name = "transactions")
public class TransactionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "portfolio_id", nullable = false)
    private Long portfolioId;

    @Column(name = "instrument_id", nullable = false)
    private Long instrumentId;

    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_type", nullable = false, length = 20)
    private TransactionType type;

    // Fecha y hora de solicitud: la rellena Hibernate al insertar y no cambia nunca
    @CreationTimestamp
    @Column(name = "requested_at", nullable = false, updatable = false)
    private Instant requestedAt;

    @Column(name = "execution_date", nullable = false)
    private LocalDate executionDate;

    @Column(name = "price", nullable = false, precision = 19, scale = 6)
    private BigDecimal price;

    @Column(name = "price_source", nullable = false, length = 50)
    private String priceSource;

    @Column(name = "shares", nullable = false, precision = 19, scale = 6)
    private BigDecimal shares;

    @Column(name = "gross_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal grossAmount;

    @Column(name = "fee", nullable = false, precision = 19, scale = 2)
    private BigDecimal fee;

    // char(3) en la base de datos: se indica el tipo CHAR para que validate lo acepte
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    // Solo en la entrada de un traspaso: la operación de salida
    @Column(name = "source_transaction_id", updatable = false)
    private Long sourceTransactionId;

    // Constructor sin argumentos que exige JPA
    protected TransactionEntity() {
    }

    // Crea la entidad a partir de una operación de dominio nueva
    public TransactionEntity(Transaction transaction) {
        this.portfolioId = transaction.portfolioId();
        this.instrumentId = transaction.instrumentId();
        this.type = transaction.type();
        this.executionDate = transaction.executionDate();
        this.price = transaction.price();
        this.priceSource = transaction.priceSource();
        this.shares = transaction.shares();
        this.grossAmount = transaction.grossAmount();
        this.fee = transaction.fee();
        this.currency = transaction.currency();
        this.sourceTransactionId = transaction.sourceTransactionId();
    }

    // Convierte la fila en una operación de dominio
    public Transaction toDomain() {
        return new Transaction(id, portfolioId, instrumentId, type, requestedAt, executionDate, price, priceSource,
                shares, grossAmount, fee, currency, sourceTransactionId);
    }
}
