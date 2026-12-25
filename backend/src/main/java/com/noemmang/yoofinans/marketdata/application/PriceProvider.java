package com.noemmang.yoofinans.marketdata.application;

import com.noemmang.yoofinans.marketdata.domain.DailyClose;
import java.util.List;

// Puerto de la fuente de precios: cambiar de proveedor no toca el caso de uso
public interface PriceProvider {

    // Indica si esta fuente cubre los valores de esa bolsa (código MIC)
    boolean supports(String exchangeMic);

    // Nombre de la fuente que se guarda junto a cada precio
    String sourceName();

    // Devuelve los cierres diarios disponibles de un valor; lanza excepción si la fuente no responde con datos
    List<DailyClose> fetchDailyCloses(String ticker, String exchangeMic);
}
