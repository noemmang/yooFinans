package com.noemmang.yoofinans.trading.adapter.out;

import com.noemmang.yoofinans.trading.application.FundOrderRepository;
import com.noemmang.yoofinans.trading.domain.FundOrder;
import com.noemmang.yoofinans.trading.domain.FundOrderStatus;
import com.noemmang.yoofinans.trading.domain.TransactionType;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

// Implementa el puerto de órdenes con JPA
@Repository
class JpaFundOrderRepository implements FundOrderRepository {

    private final SpringDataFundOrderJpa jpa;

    JpaFundOrderRepository(SpringDataFundOrderJpa jpa) {
        this.jpa = jpa;
    }

    @Override
    public FundOrder save(FundOrder order) {
        return jpa.saveAndFlush(new FundOrderEntity(order)).toDomain();
    }

    @Override
    public Optional<FundOrder> findById(Long id) {
        return jpa.findById(id).map(FundOrderEntity::toDomain);
    }

    @Override
    public List<FundOrder> findOpenByPortfolioId(Long portfolioId) {
        return jpa.findByPortfolioIdAndStatusNotOrderByIdDesc(portfolioId, FundOrderStatus.EXECUTED).stream()
                .map(FundOrderEntity::toDomain).toList();
    }

    @Override
    public List<FundOrder> findAllPending() {
        return jpa.findByStatusOrderById(FundOrderStatus.PENDING).stream().map(FundOrderEntity::toDomain).toList();
    }

    @Override
    public List<FundOrder> findPendingSells(Long portfolioId, Long instrumentId) {
        return jpa.findByPortfolioIdAndInstrumentIdAndTypeInAndStatus(portfolioId, instrumentId,
                List.of(TransactionType.SELL, TransactionType.TRANSFER_OUT),
                FundOrderStatus.PENDING).stream().map(FundOrderEntity::toDomain).toList();
    }

    @Override
    public void delete(Long id) {
        jpa.deleteById(id);
    }
}
