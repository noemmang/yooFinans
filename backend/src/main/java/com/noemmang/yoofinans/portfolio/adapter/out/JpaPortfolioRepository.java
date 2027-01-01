package com.noemmang.yoofinans.portfolio.adapter.out;

import com.noemmang.yoofinans.portfolio.application.PortfolioRepository;
import com.noemmang.yoofinans.portfolio.domain.FeeSchedule;
import com.noemmang.yoofinans.portfolio.domain.Portfolio;
import com.noemmang.yoofinans.portfolio.domain.PortfolioNameAlreadyUsedException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// Implementa el puerto de carteras con JPA y traduce entre entidad y dominio
@Repository
class JpaPortfolioRepository implements PortfolioRepository {

    // Índice único de la migración V6; PostgreSQL lo nombra en el mensaje del error por duplicado
    private static final String NAME_INDEX = "uq_portfolios_user_name";

    private final SpringDataPortfolioJpa jpa;

    JpaPortfolioRepository(SpringDataPortfolioJpa jpa) {
        this.jpa = jpa;
    }

    // Guarda y fuerza el INSERT; si dos altas con el mismo nombre coinciden a la vez, el índice único lo detecta aquí; otros errores se relanzan
    @Override
    public Portfolio save(Portfolio portfolio) {
        try {
            return jpa.saveAndFlush(new PortfolioEntity(portfolio)).toDomain();
        } catch (DataIntegrityViolationException e) {
            throw translate(e);
        }
    }

    @Override
    @Transactional
    public void rename(Long id, String name) {
        try {
            jpa.rename(id, name);
        } catch (DataIntegrityViolationException e) {
            throw translate(e);
        }
    }

    // Convierte el duplicado de nombre en su excepción de dominio; cualquier otro error se devuelve tal cual
    private static RuntimeException translate(DataIntegrityViolationException e) {
        String message = e.getMostSpecificCause().getMessage();
        return message != null && message.contains(NAME_INDEX) ? new PortfolioNameAlreadyUsedException() : e;
    }

    @Override
    public List<Portfolio> findAllByUserId(Long userId) {
        return jpa.findAllByUserIdOrderByCreatedAtAscIdAsc(userId).stream().map(PortfolioEntity::toDomain).toList();
    }

    @Override
    public Optional<Portfolio> findByIdAndUserId(Long id, Long userId) {
        return jpa.findByIdAndUserId(id, userId).map(PortfolioEntity::toDomain);
    }

    // El bloqueo solo dura lo que dure la transacción: por eso exige una (si no hay, abre una que se cierra al volver)
    @Override
    @Transactional
    public Optional<Portfolio> findByIdAndUserIdForUpdate(Long id, Long userId) {
        return jpa.findByIdAndUserIdForUpdate(id, userId).map(PortfolioEntity::toDomain);
    }

    @Override
    @Transactional
    public Optional<Portfolio> findByIdForUpdate(Long id) {
        return jpa.findByIdForUpdate(id).map(PortfolioEntity::toDomain);
    }

    @Override
    @Transactional
    public void updateFees(Long id, FeeSchedule fees) {
        jpa.updateFees(id, fees.buyFixed(), fees.buyPercent(), fees.sellFixed(), fees.sellPercent());
    }

    @Override
    @Transactional
    public void delete(Long id) {
        jpa.deleteById(id);
        jpa.flush();
    }

    @Override
    public long countByUserId(Long userId) {
        return jpa.countByUserId(userId);
    }

    @Override
    public boolean existsByUserIdAndName(Long userId, String name) {
        return jpa.existsByUserIdAndNameIgnoreCase(userId, name);
    }
}
