package com.noemmang.yoofinans.trading.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

// Posición de una cartera en un instrumento: cuántas participaciones tiene; id es null hasta que se guarda
public record Holding(Long id, Long portfolioId, Long instrumentId, BigDecimal shares) {

    // Abre una posición nueva con esas participaciones
    public static Holding open(Long portfolioId, Long instrumentId, BigDecimal shares) {
        return new Holding(null, portfolioId, instrumentId, shares);
    }

    // Devuelve la posición con más participaciones
    public Holding add(BigDecimal moreShares) {
        return new Holding(id, portfolioId, instrumentId, shares.add(moreShares));
    }

    // Devuelve la posición con menos participaciones; lanza InsufficientSharesException si se piden más de las que hay
    public Holding remove(BigDecimal fewerShares) {
        if (fewerShares.compareTo(shares) > 0) {
            throw new InsufficientSharesException();
        }
        return new Holding(id, portfolioId, instrumentId, shares.subtract(fewerShares));
    }

    // Participaciones que corresponden a un porcentaje de la posición, a 6 decimales hacia abajo (100 es todo)
    public BigDecimal portion(BigDecimal percent) {
        return shares.multiply(percent).divide(new BigDecimal("100"), 6, RoundingMode.DOWN);
    }

    // Indica si ya no quedan participaciones (la fila se borra en lugar de guardarse a cero)
    public boolean isEmpty() {
        return shares.signum() == 0;
    }
}
