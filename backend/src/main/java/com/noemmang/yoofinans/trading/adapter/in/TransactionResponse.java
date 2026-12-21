package com.noemmang.yoofinans.trading.adapter.in;

import com.noemmang.yoofinans.trading.domain.Transaction;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

// Datos de una operación para la API; type es BUY o SELL
public record TransactionResponse(Long id, Long instrumentId, String type, Instant requestedAt, LocalDate executionDate,
                                  BigDecimal price, String priceSource, BigDecimal shares, BigDecimal grossAmount,
                                  BigDecimal fee, String currency) {

    // Convierte una operación de dominio en su respuesta
    static TransactionResponse from(Transaction transaction) {
        return new TransactionResponse(transaction.id(), transaction.instrumentId(), transaction.type().name(),
                transaction.requestedAt(), transaction.executionDate(), transaction.price(), transaction.priceSource(),
                transaction.shares(), transaction.grossAmount(), transaction.fee(), transaction.currency());
    }
}
