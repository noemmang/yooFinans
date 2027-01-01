package com.noemmang.yoofinans.trading.application;

import com.noemmang.yoofinans.trading.domain.Transaction;
import com.noemmang.yoofinans.trading.domain.TransactionPage;
import com.noemmang.yoofinans.trading.domain.TransactionType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

// Puerto de persistencia del historial de operaciones; las operaciones no se borran y solo cambia su comisión
public interface TransactionRepository {

    // Guarda una operación nueva y la devuelve con id y fecha de solicitud
    Transaction save(Transaction transaction);

    // Cambia la comisión de una operación ya guardada
    void updateFee(Long id, BigDecimal fee);

    // Operaciones de una cartera, de la más reciente a la más antigua (por fecha de ejecución y, a igual fecha, por orden de alta)
    List<Transaction> findAllByPortfolioId(Long portfolioId);

    // Página del historial en el mismo orden; type e instrumentId filtran y null significa todos
    TransactionPage findPage(Long portfolioId, TransactionType type, Long instrumentId, int page, int size);

    // Fecha de ejecución de la última operación de un instrumento en la cartera, o vacío si no tiene ninguna
    Optional<LocalDate> findLastExecutionDate(Long portfolioId, Long instrumentId);
}
