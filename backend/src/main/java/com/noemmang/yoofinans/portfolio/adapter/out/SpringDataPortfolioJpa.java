package com.noemmang.yoofinans.portfolio.adapter.out;

import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// Repositorio Spring Data de la tabla portfolios; solo lo usa el adaptador de este paquete
interface SpringDataPortfolioJpa extends JpaRepository<PortfolioEntity, Long> {

    // Carteras de un usuario, de la más antigua a la más reciente
    List<PortfolioEntity> findAllByUserIdOrderByCreatedAtAscIdAsc(Long userId);

    // Busca una cartera solo si es de ese usuario
    Optional<PortfolioEntity> findByIdAndUserId(Long id, Long userId);

    // Busca una cartera de ese usuario y bloquea su fila (SELECT ... FOR UPDATE) hasta el final de la transacción
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PortfolioEntity p where p.id = :id and p.userId = :userId")
    Optional<PortfolioEntity> findByIdAndUserIdForUpdate(@Param("id") Long id, @Param("userId") Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PortfolioEntity p where p.id = :id")
    Optional<PortfolioEntity> findByIdForUpdate(@Param("id") Long id);

    // Cambia el nombre de una cartera con un UPDATE directo
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update PortfolioEntity p set p.name = :name where p.id = :id")
    int rename(@Param("id") Long id, @Param("name") String name);

    // Fija las cuatro comisiones de una cartera con un UPDATE directo
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update PortfolioEntity p set p.buyFeeFixed = :buyFixed, p.buyFeePercent = :buyPercent, "
            + "p.sellFeeFixed = :sellFixed, p.sellFeePercent = :sellPercent where p.id = :id")
    int updateFees(@Param("id") Long id, @Param("buyFixed") BigDecimal buyFixed, @Param("buyPercent") BigDecimal buyPercent,
                   @Param("sellFixed") BigDecimal sellFixed, @Param("sellPercent") BigDecimal sellPercent);

    // Cuenta las carteras de un usuario
    long countByUserId(Long userId);

    // Indica si el usuario ya tiene una cartera con ese nombre, sin distinguir mayúsculas
    boolean existsByUserIdAndNameIgnoreCase(Long userId, String name);
}
