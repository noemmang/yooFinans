package com.noemmang.yoofinans.alerts.application;

import com.noemmang.yoofinans.alerts.domain.PriceAlert;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

// Puerto de persistencia de las alertas de precio
public interface AlertRepository {

    // Guarda una alerta nueva y la devuelve con su id
    PriceAlert save(PriceAlert alert);

    // Alertas de un usuario, de la más reciente a la más antigua
    List<PriceAlert> findAllByUserId(Long userId);

    // Alertas de todos los usuarios que aún no han saltado, para el Job
    List<PriceAlert> findPending();

    int countByUserId(Long userId);

    // Avisos saltados que el usuario aún no ha visto
    int countUnseen(Long userId);

    // Marca la alerta como saltada solo si existe y seguía pendiente; devuelve si lo hizo
    boolean trigger(Long id, LocalDate date, BigDecimal price);

    // Marca como vistos los avisos saltados del usuario
    void markSeen(Long userId);

    // Borra la alerta solo si es del usuario; devuelve si borró algo
    boolean delete(Long userId, Long id);
}
