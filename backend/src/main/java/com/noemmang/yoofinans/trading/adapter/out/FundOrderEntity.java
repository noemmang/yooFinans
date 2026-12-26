package com.noemmang.yoofinans.trading.adapter.out;

import com.noemmang.yoofinans.trading.domain.FundOrder;
import com.noemmang.yoofinans.trading.domain.FundOrderStatus;
import com.noemmang.yoofinans.trading.domain.RejectionReason;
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

// Fila de la tabla fund_orders
@Entity
@Table(name = "fund_orders")
public class FundOrderEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "portfolio_id", nullable = false)
    private Long portfolioId;

    @Column(name = "instrument_id", nullable = false)
    private Long instrumentId;

    @Enumerated(EnumType.STRING)
    @Column(name = "order_type", nullable = false, length = 20)
    private TransactionType type;

    @Column(name = "amount", precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "shares", precision = 19, scale = 6)
    private BigDecimal shares;

    @Column(name = "fee_fixed", nullable = false, precision = 19, scale = 2)
    private BigDecimal feeFixed;

    @Column(name = "fee_percent", nullable = false, precision = 9, scale = 4)
    private BigDecimal feePercent;

    @Column(name = "requested_at", nullable = false, updatable = false)
    private Instant requestedAt;

    @Column(name = "valuation_date", nullable = false)
    private LocalDate valuationDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 10)
    private FundOrderStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "rejection_reason", length = 40)
    private RejectionReason rejectionReason;

    @Column(name = "transaction_id")
    private Long transactionId;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Column(name = "target_instrument_id")
    private Long targetInstrumentId;

    protected FundOrderEntity() {
    }

    FundOrderEntity(FundOrder order) {
        this.id = order.id();
        this.portfolioId = order.portfolioId();
        this.instrumentId = order.instrumentId();
        this.type = order.type();
        this.amount = order.amount();
        this.shares = order.shares();
        this.feeFixed = order.feeFixed();
        this.feePercent = order.feePercent();
        this.requestedAt = order.requestedAt();
        this.valuationDate = order.valuationDate();
        this.status = order.status();
        this.rejectionReason = order.rejectionReason();
        this.transactionId = order.transactionId();
        this.resolvedAt = order.resolvedAt();
        this.targetInstrumentId = order.targetInstrumentId();
    }

    FundOrder toDomain() {
        return new FundOrder(id, portfolioId, instrumentId, type, amount, shares, feeFixed, feePercent, requestedAt,
                valuationDate, status, rejectionReason, transactionId, resolvedAt, targetInstrumentId);
    }
}
