package com.noemmang.yoofinans.marketdata.adapter.out;

import com.noemmang.yoofinans.marketdata.application.MarketPriceRepository;
import com.noemmang.yoofinans.marketdata.domain.MarketPrice;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// Implementa el puerto de precios con JPA y traduce entre entidad y dominio
@Repository
class JpaMarketPriceRepository implements MarketPriceRepository {

    private final SpringDataMarketPriceJpa jpa;

    JpaMarketPriceRepository(SpringDataMarketPriceJpa jpa) {
        this.jpa = jpa;
    }

    // Devuelve fecha y cierre de cada precio vigente del instrumento
    @Override
    public Map<LocalDate, BigDecimal> findClosesByInstrumentId(Long instrumentId) {
        Map<LocalDate, BigDecimal> closes = new HashMap<>();
        for (MarketPriceEntity entity : jpa.findByInstrumentIdAndSupersededAtIsNull(instrumentId)) {
            closes.put(entity.getPriceDate(), entity.getClosePrice());
        }
        return closes;
    }

    // Devuelve los precios vigentes del rango, ordenados por fecha
    @Override
    public List<MarketPrice> findByInstrumentIdBetween(Long instrumentId, LocalDate from, LocalDate to) {
        return jpa.findByInstrumentIdAndPriceDateBetweenAndSupersededAtIsNullOrderByPriceDate(instrumentId, from, to)
                .stream().map(MarketPriceEntity::toDomain).toList();
    }

    // Devuelve el precio vigente de la sesión más reciente
    @Override
    public Optional<MarketPrice> findLatestByInstrumentId(Long instrumentId) {
        return jpa.findFirstByInstrumentIdAndSupersededAtIsNullOrderByPriceDateDesc(instrumentId).map(MarketPriceEntity::toDomain);
    }

    // Devuelve el precio vigente de una fecha exacta
    @Override
    public Optional<MarketPrice> findByInstrumentIdAndPriceDate(Long instrumentId, LocalDate priceDate) {
        return jpa.findFirstByInstrumentIdAndPriceDateAndSupersededAtIsNullOrderByIdDesc(instrumentId, priceDate)
                .map(MarketPriceEntity::toDomain);
    }

    // Inserta los precios en una sola transacción (saveAll de Spring Data ya lo es)
    @Override
    public void saveAll(List<MarketPrice> prices) {
        jpa.saveAll(prices.stream().map(MarketPriceEntity::new).toList());
    }

    // Por cada corrección, primero marca como sustituido el precio vigente y después inserta el nuevo; todo en una transacción
    @Override
    @Transactional
    public void saveCorrections(List<MarketPrice> corrections) {
        Instant now = Instant.now();
        for (MarketPrice price : corrections) {
            jpa.supersedeCurrent(price.instrumentId(), price.priceDate(), price.source(), now);
            jpa.save(new MarketPriceEntity(price));
        }
    }
}
