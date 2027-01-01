package com.noemmang.yoofinans.trading.adapter.out;

import com.noemmang.yoofinans.trading.application.HoldingRepository;
import com.noemmang.yoofinans.trading.domain.Holding;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

// Implementa el puerto de posiciones con JPA y traduce entre entidad y dominio
@Repository
class JpaHoldingRepository implements HoldingRepository {

    private final SpringDataHoldingJpa jpa;

    JpaHoldingRepository(SpringDataHoldingJpa jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<Holding> findByPortfolioIdAndInstrumentId(Long portfolioId, Long instrumentId) {
        return jpa.findByPortfolioIdAndInstrumentId(portfolioId, instrumentId).map(HoldingEntity::toDomain);
    }

    @Override
    public List<Holding> findAllByPortfolioId(Long portfolioId) {
        return jpa.findAllByPortfolioIdOrderByInstrumentIdAsc(portfolioId).stream().map(HoldingEntity::toDomain).toList();
    }

    // Guarda y fuerza el INSERT o UPDATE para que las restricciones de la base fallen aquí
    @Override
    public Holding save(Holding holding) {
        return jpa.saveAndFlush(new HoldingEntity(holding)).toDomain();
    }

    @Override
    public void delete(Long id) {
        jpa.deleteById(id);
    }

    @Override
    public List<Long> findUserIdsByInstrumentId(Long instrumentId) {
        return jpa.findUserIdsByInstrumentId(instrumentId);
    }
}
