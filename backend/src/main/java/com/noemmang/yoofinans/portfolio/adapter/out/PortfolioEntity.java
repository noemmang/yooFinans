package com.noemmang.yoofinans.portfolio.adapter.out;

import com.noemmang.yoofinans.portfolio.domain.FeeSchedule;
import com.noemmang.yoofinans.portfolio.domain.Portfolio;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

// Fila de la tabla portfolios; es la entidad JPA, distinta del Portfolio de dominio
@Entity
@Table(name = "portfolios")
public class PortfolioEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "name", nullable = false, length = 50)
    private String name;

    // char(3) en la base de datos: se indica el tipo CHAR para que validate lo acepte
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Column(name = "initial_cash", nullable = false, precision = 19, scale = 2)
    private BigDecimal initialCash;

    @Column(name = "cash_balance", nullable = false, precision = 19, scale = 2)
    private BigDecimal cashBalance;

    @Column(name = "buy_fee_fixed", nullable = false, precision = 19, scale = 2)
    private BigDecimal buyFeeFixed;

    @Column(name = "buy_fee_percent", nullable = false, precision = 7, scale = 4)
    private BigDecimal buyFeePercent;

    @Column(name = "sell_fee_fixed", nullable = false, precision = 19, scale = 2)
    private BigDecimal sellFeeFixed;

    @Column(name = "sell_fee_percent", nullable = false, precision = 7, scale = 4)
    private BigDecimal sellFeePercent;

    // Fecha de alta: la rellena Hibernate al insertar y no cambia nunca
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    // Constructor sin argumentos que exige JPA
    protected PortfolioEntity() {
    }

    // Crea la entidad a partir de una cartera de dominio nueva
    public PortfolioEntity(Portfolio portfolio) {
        this.userId = portfolio.userId();
        this.name = portfolio.name();
        this.currency = portfolio.currency();
        this.initialCash = portfolio.initialCash();
        this.cashBalance = portfolio.cashBalance();
        this.buyFeeFixed = portfolio.fees().buyFixed();
        this.buyFeePercent = portfolio.fees().buyPercent();
        this.sellFeeFixed = portfolio.fees().sellFixed();
        this.sellFeePercent = portfolio.fees().sellPercent();
    }

    // Convierte la fila en una cartera de dominio
    public Portfolio toDomain() {
        FeeSchedule fees = new FeeSchedule(buyFeeFixed, buyFeePercent, sellFeeFixed, sellFeePercent);
        return new Portfolio(id, userId, name, currency, initialCash, cashBalance, fees, createdAt);
    }
}
