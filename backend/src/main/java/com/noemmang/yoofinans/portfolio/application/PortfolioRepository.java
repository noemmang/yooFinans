package com.noemmang.yoofinans.portfolio.application;

import com.noemmang.yoofinans.portfolio.domain.Portfolio;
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

    // Cuenta las carteras de un usuario
    long countByUserId(Long userId);

    // Indica si el usuario ya tiene una cartera con ese nombre, sin distinguir mayúsculas
    boolean existsByUserIdAndName(Long userId, String name);
}