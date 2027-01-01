package com.noemmang.yoofinans.portfolio.application;

import com.noemmang.yoofinans.portfolio.domain.FeeSchedule;

// Puerto para aplicar las comisiones de una cartera a las operaciones ya hechas; lo implementa trading
public interface PastTradeFees {

    // Recalcula la comisión de todo el historial de la cartera
    void recalculate(Long portfolioId, FeeSchedule fees);
}
