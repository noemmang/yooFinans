package com.noemmang.yoofinans.marketdata.adapter.out;

import com.noemmang.yoofinans.marketdata.application.MarketPriceRepository;
import com.noemmang.yoofinans.marketdata.domain.MarketPrice;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Repository;

// Implementa el puerto de precios con JPA y traduce entre entidad y dominio
@Repository
class JpaMarketPriceRepository implements MarketPriceRepository {

    private final SpringDataMarketPriceJpa jpa;

    JpaMarketPriceRepository(SpringDataMarketPriceJpa jpa) {
        this.jpa = jpa;
    }

    // Devuelve fecha y cierre de cada precio guardado del instrumento
    @Override
    public Map<LocalDate, BigDecimal> findClosesByInstrumentId(Long instrumentId) {
        Map<LocalDate, BigDecimal> closes = new HashMap<>();
        for (MarketPriceEntity entity : jpa.findByInstrumentId(instrumentId)) {
            closes.put(entity.getPriceDate(), entity.getClosePrice());
        }
        return closes;
    }

    // Devuelve los precios del rango, ordenados por fecha
    @Override
    public List<MarketPrice> findByInstrumentIdBetween(Long instrumentId, LocalDate from, LocalDate to) {
        return jpa.findByInstrumentIdAndPriceDateBetweenOrderByPriceDate(instrumentId, from, to).stream()
                .map(MarketPriceEntity::toDomain).toList();
    }

    // Inserta los precios en una sola transacción (saveAll de Spring Data ya lo es)
    @Override
    public void saveAll(List<MarketPrice> prices) {
        jpa.saveAll(prices.stream().map(MarketPriceEntity::new).toList());
    }
}
