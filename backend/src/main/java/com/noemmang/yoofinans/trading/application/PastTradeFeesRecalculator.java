package com.noemmang.yoofinans.trading.application;

import com.noemmang.yoofinans.portfolio.application.PastTradeFees;
import com.noemmang.yoofinans.portfolio.domain.FeeSchedule;
import com.noemmang.yoofinans.trading.domain.Transaction;
import java.math.BigDecimal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Aplica las comisiones actuales a las compras y ventas anteriores; participaciones e importes no cambian
@Service
public class PastTradeFeesRecalculator implements PastTradeFees {

    private final TransactionRepository transactionRepository;

    public PastTradeFeesRecalculator(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    // Si alguna venta quedara con más comisión que importe, lanza y no se cambia nada
    @Override
    @Transactional
    public void recalculate(Long portfolioId, FeeSchedule fees) {
        for (Transaction transaction : transactionRepository.findAllByPortfolioId(portfolioId)) {
            BigDecimal fee = transaction.feeUnder(fees);
            if (fee.compareTo(transaction.fee()) != 0) {
                transactionRepository.updateFee(transaction.id(), fee);
            }
        }
    }
}
