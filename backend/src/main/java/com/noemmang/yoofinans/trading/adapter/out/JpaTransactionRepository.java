package com.noemmang.yoofinans.trading.adapter.out;

import com.noemmang.yoofinans.trading.application.TransactionRepository;
import com.noemmang.yoofinans.trading.domain.Transaction;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

// Implementa el puerto del historial con JPA y traduce entre entidad y dominio
@Repository
class JpaTransactionRepository implements TransactionRepository {

    private final SpringDataTransactionJpa jpa;

    JpaTransactionRepository(SpringDataTransactionJpa jpa) {
        this.jpa = jpa;
    }

    // Guarda y fuerza el INSERT para que cualquier restricción de la base falle aquí y no al final de la transacción
    @Override
    public Transaction save(Transaction transaction) {
        return jpa.saveAndFlush(new TransactionEntity(transaction)).toDomain();
    }

    @Override
    public List<Transaction> findAllByPortfolioId(Long portfolioId) {
        return jpa.findAllByPortfolioIdOrderByExecutionDateDescIdDesc(portfolioId).stream()
                .map(TransactionEntity::toDomain).toList();
    }

    @Override
    public Optional<LocalDate> findLastExecutionDate(Long portfolioId) {
        return Optional.ofNullable(jpa.findLastExecutionDate(portfolioId));
    }
}
