package com.noemmang.yoofinans.trading.domain;

import com.noemmang.yoofinans.portfolio.domain.FeeSchedule;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;

// Operación de compra o venta ya calculada; id y requestedAt son null hasta que se guarda
// grossAmount es lo invertido (compra) o lo obtenido (venta) sin comisión; una compra aporta gross+fee y una venta retira gross-fee
public record Transaction(Long id, Long portfolioId, Long instrumentId, TransactionType type, Instant requestedAt,
                          LocalDate executionDate, BigDecimal price, String priceSource, BigDecimal shares,
                          BigDecimal grossAmount, BigDecimal fee, String currency, Long sourceTransactionId) {

    // Operación sin origen: todas menos la entrada de un traspaso
    public Transaction(Long id, Long portfolioId, Long instrumentId, TransactionType type, Instant requestedAt,
                       LocalDate executionDate, BigDecimal price, String priceSource, BigDecimal shares,
                       BigDecimal grossAmount, BigDecimal fee, String currency) {
        this(id, portfolioId, instrumentId, type, requestedAt, executionDate, price, priceSource, shares, grossAmount,
                fee, currency, null);
    }

    // La misma operación enlazada con la salida de su traspaso
    public Transaction linkedTo(Long sourceId) {
        return new Transaction(id, portfolioId, instrumentId, type, requestedAt, executionDate, price, priceSource,
                shares, grossAmount, fee, currency, sourceId);
    }

    // Comisión que le corresponde con esas tarifas; los traspasos no tienen
    public BigDecimal feeUnder(FeeSchedule fees) {
        BigDecimal result = switch (type) {
            case BUY -> fees.buyFee(grossAmount);
            case SELL -> fees.sellFee(grossAmount);
            case TRANSFER_OUT, TRANSFER_IN -> fee;
        };
        if (type == TransactionType.SELL && result.compareTo(grossAmount) > 0) {
            throw new CommissionExceedsProceedsException();
        }
        return result;
    }

    public static final int SHARES_SCALE = 6;
    public static final int MONEY_SCALE = 2;

    // Calcula una compra por importe: participaciones = importe / precio redondeado hacia abajo a 6 decimales, comisión sobre el importe
    // Lanza IllegalArgumentException si el importe no es positivo o tiene más de 2 decimales, y AmountTooSmallException si no compra ni una milmillonésima
    public static Transaction buy(Long portfolioId, Long instrumentId, LocalDate executionDate, BigDecimal price,
                                  String priceSource, String currency, BigDecimal amount, FeeSchedule fees) {
        if (amount.signum() <= 0 || amount.scale() > MONEY_SCALE) {
            throw new IllegalArgumentException("Amount must be positive with at most 2 decimals");
        }
        BigDecimal gross = amount.setScale(MONEY_SCALE);
        BigDecimal shares = gross.divide(price, SHARES_SCALE, RoundingMode.DOWN);
        if (shares.signum() == 0) {
            throw new AmountTooSmallException();
        }
        return new Transaction(null, portfolioId, instrumentId, TransactionType.BUY, null, executionDate, price,
                priceSource, shares, gross, fees.buyFee(gross), currency);
    }

    // Calcula una venta por participaciones: importe bruto = participaciones x precio redondeado a céntimos (mitad hacia arriba), comisión sobre ese importe
    // Lanza IllegalArgumentException si las participaciones no son positivas o tienen más de 6 decimales, AmountTooSmallException si el importe sale 0,00 y CommissionExceedsProceedsException si la comisión supera lo vendido
    public static Transaction sell(Long portfolioId, Long instrumentId, LocalDate executionDate, BigDecimal price,
                                   String priceSource, String currency, BigDecimal shares, FeeSchedule fees) {
        if (shares.signum() <= 0 || shares.scale() > SHARES_SCALE) {
            throw new IllegalArgumentException("Shares must be positive with at most 6 decimals");
        }
        BigDecimal normalizedShares = shares.setScale(SHARES_SCALE);
        BigDecimal gross = normalizedShares.multiply(price).setScale(MONEY_SCALE, RoundingMode.HALF_UP);
        if (gross.signum() <= 0) {
            throw new AmountTooSmallException();
        }
        BigDecimal fee = fees.sellFee(gross);
        if (fee.compareTo(gross) > 0) {
            throw new CommissionExceedsProceedsException();
        }
        return new Transaction(null, portfolioId, instrumentId, TransactionType.SELL, null, executionDate, price,
                priceSource, normalizedShares, gross, fee, currency);
    }
}
