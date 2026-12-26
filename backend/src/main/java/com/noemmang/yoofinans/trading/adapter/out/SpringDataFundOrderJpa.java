package com.noemmang.yoofinans.trading.adapter.out;

import com.noemmang.yoofinans.trading.domain.FundOrderStatus;
import com.noemmang.yoofinans.trading.domain.TransactionType;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

// Consultas de Spring Data sobre fund_orders
interface SpringDataFundOrderJpa extends JpaRepository<FundOrderEntity, Long> {

    List<FundOrderEntity> findByPortfolioIdAndStatusNotOrderByIdDesc(Long portfolioId, FundOrderStatus status);

    List<FundOrderEntity> findByStatusOrderById(FundOrderStatus status);

    List<FundOrderEntity> findByPortfolioIdAndInstrumentIdAndTypeInAndStatus(Long portfolioId, Long instrumentId,
                                                                          Collection<TransactionType> types,
                                                                            FundOrderStatus status);
}
