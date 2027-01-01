package com.noemmang.yoofinans.portfolio.application;

import com.noemmang.yoofinans.portfolio.domain.FeeSchedule;
import com.noemmang.yoofinans.portfolio.domain.Portfolio;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

// Puerto de persistencia de carteras
public interface PortfolioRepository {

    // Guarda una cartera nueva y la devuelve con id y fecha; lanza PortfolioNameAlreadyUsedException si el usuario ya tiene ese nombre
    Portfolio save(Portfolio portfolio);

    // Carteras de un usuario, de la más antigua a la más reciente
    List<Portfolio> findAllByUserId(Long userId);

    // Busca una cartera solo si pertenece a ese usuario
    Optional<Portfolio> findByIdAndUserId(Long id, Long userId);

    // Como findByIdAndUserId pero bloquea la fila hasta el final de la transacción, para que dos operaciones de la misma cartera no se pisen
    Optional<Portfolio> findByIdAndUserIdForUpdate(Long id, Long userId);

    // Como findByIdAndUserIdForUpdate sin filtrar por usuario; solo para procesos internos
    Optional<Portfolio> findByIdForUpdate(Long id);

    // Cambia el nombre; debe llamarse con la fila bloqueada y lanza PortfolioNameAlreadyUsedException si el usuario ya lo usa
    void rename(Long id, String name);

    // Fija las comisiones de la cartera; debe llamarse con la fila bloqueada
    void updateFees(Long id, FeeSchedule fees);

    // Borra la cartera y, en cascada, su historial, posiciones, planes y avisos; debe llamarse con la fila bloqueada
    void delete(Long id);

    // Cuenta las carteras de un usuario
    long countByUserId(Long userId);

    // Indica si el usuario ya tiene una cartera con ese nombre, sin distinguir mayúsculas
    boolean existsByUserIdAndName(Long userId, String name);
}
