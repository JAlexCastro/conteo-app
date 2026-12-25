package com.example.conteoApp.stock.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

public interface ProductoJpaRepository extends JpaRepository<ProductoEntity, Long> {
    Optional<ProductoEntity> findByCodigo(String codigo);

    @Modifying
    @Transactional
    @Query("delete from ProductoEntity p where not exists (select s.id from StockRecordEntity s where s.producto = p)")
    int eliminarProductosSinStock();
}
