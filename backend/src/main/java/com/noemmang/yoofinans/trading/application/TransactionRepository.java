package com.noemmang.yoofinans.trading.application;

import com.noemmang.yoofinans.trading.domain.Transaction;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

// Puerto de persistencia del historial de operaciones; solo se añaden operaciones, nunca se cambian ni se borran
public interface TransactionRepository {

    // Guarda una operación nueva y la devuelve con id y fecha de solicitud
    Transaction save(Transaction transaction);

    // Operaciones de una cartera, de la más reciente a la más antigua (por fecha de ejecución y, a igual fecha, por orden de alta)
    List<Transaction> findAllByPortfolioId(Long portfolioId);

    // Fecha de ejecución de la última operación de la cartera, o vacío si no tiene ninguna
    Optional<LocalDate> findLastExecutionDate(Long portfolioId);
}
