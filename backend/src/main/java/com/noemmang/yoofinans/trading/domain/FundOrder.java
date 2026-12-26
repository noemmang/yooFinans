package com.noemmang.yoofinans.trading.domain;

import com.noemmang.yoofinans.portfolio.domain.FeeSchedule;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

// Orden de compra (por importe) o venta (por participaciones) de un fondo, pendiente de su valor liquidativo
public record FundOrder(Long id, Long portfolioId, Long instrumentId, TransactionType type, BigDecimal amount,
                        BigDecimal shares, BigDecimal feeFixed, BigDecimal feePercent, Instant requestedAt,
                        LocalDate valuationDate, FundOrderStatus status, RejectionReason rejectionReason,
                        Long transactionId, Instant resolvedAt, Long targetInstrumentId) {

    // Orden de compra o venta, sin fondo de destino
    public FundOrder(Long id, Long portfolioId, Long instrumentId, TransactionType type, BigDecimal amount,
                     BigDecimal shares, BigDecimal feeFixed, BigDecimal feePercent, Instant requestedAt,
                     LocalDate valuationDate, FundOrderStatus status, RejectionReason rejectionReason,
                     Long transactionId, Instant resolvedAt) {
        this(id, portfolioId, instrumentId, type, amount, shares, feeFixed, feePercent, requestedAt, valuationDate,
                status, rejectionReason, transactionId, resolvedAt, null);
    }

    // Orden de traspaso por participaciones del origen; no lleva comisión
    public static FundOrder transfer(Long portfolioId, Long fromInstrumentId, Long toInstrumentId, BigDecimal shares,
                                     Instant now, LocalTime cutoff) {
        return new FundOrder(null, portfolioId, fromInstrumentId, TransactionType.TRANSFER_OUT, null, shares,
                BigDecimal.ZERO, BigDecimal.ZERO, now, valuationDate(now, cutoff), FundOrderStatus.PENDING, null,
                null, null, toInstrumentId);
    }

    // Zona en la que los fondos irlandeses fijan su hora límite
    public static final ZoneId ZONE = ZoneId.of("Europe/Dublin");
    // Hora límite si el fondo no tiene una propia: la más temprana conocida
    public static final LocalTime DEFAULT_CUTOFF = LocalTime.of(11, 0);
    // Días desde la fecha de valoración en los que se acepta un valor liquidativo (festivos del fondo)
    public static final int MAX_WAIT_DAYS = 7;

    // Orden de compra por importe, con la comisión de compra vigente
    public static FundOrder buy(Long portfolioId, Long instrumentId, BigDecimal amount, FeeSchedule fees,
                                Instant now, LocalTime cutoff) {
        return new FundOrder(null, portfolioId, instrumentId, TransactionType.BUY, amount, null, fees.buyFixed(),
                fees.buyPercent(), now, valuationDate(now, cutoff), FundOrderStatus.PENDING, null, null, null);
    }

    // Orden de venta por participaciones, con la comisión de venta vigente
    public static FundOrder sell(Long portfolioId, Long instrumentId, BigDecimal shares, FeeSchedule fees,
                                 Instant now, LocalTime cutoff) {
        return new FundOrder(null, portfolioId, instrumentId, TransactionType.SELL, null, shares, fees.sellFixed(),
                fees.sellPercent(), now, valuationDate(now, cutoff), FundOrderStatus.PENDING, null, null, null);
    }

    // Antes de la hora límite vale el mismo día; a partir de ella, el siguiente; sábados y domingos pasan al lunes
    public static LocalDate valuationDate(Instant requestedAt, LocalTime cutoff) {
        ZonedDateTime local = requestedAt.atZone(ZONE);
        LocalDate date = local.toLocalTime().isBefore(cutoff) ? local.toLocalDate() : local.toLocalDate().plusDays(1);
        while (date.getDayOfWeek() == DayOfWeek.SATURDAY || date.getDayOfWeek() == DayOfWeek.SUNDAY) {
            date = date.plusDays(1);
        }
        return date;
    }

    // Solo se puede anular una orden pendiente y antes de la hora límite de su día de valoración
    public boolean cancellableAt(Instant now, LocalTime cutoff) {
        return status == FundOrderStatus.PENDING
                && now.isBefore(valuationDate.atTime(cutoff).atZone(ZONE).toInstant());
    }

    // Comisiones con las que se calcula la operación: las de cuando se dio la orden
    public FeeSchedule fees() {
        return new FeeSchedule(feeFixed, feePercent, feeFixed, feePercent);
    }

    public FundOrder executed(Long newTransactionId, Instant now) {
        return new FundOrder(id, portfolioId, instrumentId, type, amount, shares, feeFixed, feePercent, requestedAt,
                valuationDate, FundOrderStatus.EXECUTED, null, newTransactionId, now, targetInstrumentId);
    }

    public FundOrder rejected(RejectionReason reason, Instant now) {
        return new FundOrder(id, portfolioId, instrumentId, type, amount, shares, feeFixed, feePercent, requestedAt,
                valuationDate, FundOrderStatus.REJECTED, reason, null, now, targetInstrumentId);
    }
}
