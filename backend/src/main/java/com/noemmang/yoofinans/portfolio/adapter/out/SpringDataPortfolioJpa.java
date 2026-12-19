package com.noemmang.yoofinans.portfolio.adapter.out;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

// Repositorio Spring Data de la tabla portfolios; solo lo usa el adaptador de este paquete
interface SpringDataPortfolioJpa extends JpaRepository<PortfolioEntity, Long> {

    // Carteras de un usuario, de la más antigua a la más reciente
    List<PortfolioEntity> findAllByUserIdOrderByCreatedAtAscIdAsc(Long userId);

    // Busca una cartera solo si es de ese usuario
    Optional<PortfolioEntity> findByIdAndUserId(Long id, Long userId);

    // Cuenta las carteras de un usuario
    long countByUserId(Long userId);

    // Indica si el usuario ya tiene una cartera con ese nombre, sin distinguir mayúsculas
    boolean existsByUserIdAndNameIgnoreCase(Long userId, String name);
}