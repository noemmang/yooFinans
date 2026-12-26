package com.noemmang.yoofinans.trading.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

// Traspaso entre fondos: la salida del origen y la entrada en el destino, en la misma sesión y sin comisión
public record Transfer(Transaction out, Transaction in) {

    // Calcula las dos patas: el importe que sale del origen se invierte entero en el destino
    // Lanza AmountTooSmallException si el importe sale 0,00 o no alcanza ninguna participación del destino
    public static Transfer of(Long portfolioId, Long fromInstrumentId, Long toInstrumentId, LocalDate date,
                              BigDecimal fromPrice, String fromSource, BigDecimal toPrice, String toSource,
                              String currency, BigDecimal shares) {
        if (shares.signum() <= 0 || shares.scale() > Transaction.SHARES_SCALE) {
            throw new IllegalArgumentException("Shares must be positive with at most 6 decimals");
        }
        BigDecimal outShares = shares.setScale(Transaction.SHARES_SCALE);
        BigDecimal amount = outShares.multiply(fromPrice).setScale(Transaction.MONEY_SCALE, RoundingMode.HALF_UP);
        if (amount.signum() <= 0) {
            throw new AmountTooSmallException();
        }
        BigDecimal inShares = amount.divide(toPrice, Transaction.SHARES_SCALE, RoundingMode.DOWN);
        if (inShares.signum() == 0) {
            throw new AmountTooSmallException();
        }
        BigDecimal noFee = BigDecimal.ZERO.setScale(Transaction.MONEY_SCALE);
        return new Transfer(
                new Transaction(null, portfolioId, fromInstrumentId, TransactionType.TRANSFER_OUT, null, date,
                        fromPrice, fromSource, outShares, amount, noFee, currency),
                new Transaction(null, portfolioId, toInstrumentId, TransactionType.TRANSFER_IN, null, date,
                        toPrice, toSource, inShares, amount, noFee, currency));
    }
}
