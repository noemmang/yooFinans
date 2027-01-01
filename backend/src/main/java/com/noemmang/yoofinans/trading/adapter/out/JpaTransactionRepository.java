package com.noemmang.yoofinans.trading.adapter.out;

import com.noemmang.yoofinans.trading.application.TransactionRepository;
import com.noemmang.yoofinans.trading.domain.Transaction;
import com.noemmang.yoofinans.trading.domain.TransactionPage;
import com.noemmang.yoofinans.trading.domain.TransactionType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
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
    public void updateFee(Long id, BigDecimal fee) {
        jpa.updateFee(id, fee);
    }

    @Override
    public List<Transaction> findAllByPortfolioId(Long portfolioId) {
        return jpa.findAllByPortfolioIdOrderByExecutionDateDescIdDesc(portfolioId).stream()
                .map(TransactionEntity::toDomain).toList();
    }

    @Override
    public TransactionPage findPage(Long portfolioId, TransactionType type, Long instrumentId, int page, int size) {
        Set<TransactionType> types = type == null ? EnumSet.allOf(TransactionType.class) : EnumSet.of(type);
        Page<TransactionEntity> found = jpa.findPage(portfolioId, types, instrumentId == null ? 0L : instrumentId,
                PageRequest.of(page, size));
        return new TransactionPage(found.map(TransactionEntity::toDomain).getContent(), page,
                found.getTotalPages(), found.getTotalElements());
    }

    @Override
    public Optional<LocalDate> findLastExecutionDate(Long portfolioId, Long instrumentId) {
        return Optional.ofNullable(jpa.findLastExecutionDate(portfolioId, instrumentId));
    }
}
