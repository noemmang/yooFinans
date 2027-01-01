package com.noemmang.yoofinans.marketdata.application;

import com.noemmang.yoofinans.instruments.domain.Instrument;
import java.math.BigDecimal;
import java.time.LocalDate;

// Puerto para reaccionar cuando la fuente corrige cierres; lo implementa trading para no invertir la dependencia
public interface PriceCorrectionListener {

    // date y los precios son los de la sesión corregida más reciente; sessions, cuántas se han corregido
    void pricesCorrected(Instrument instrument, LocalDate date, BigDecimal previousPrice, BigDecimal price,
                         int sessions);
}
