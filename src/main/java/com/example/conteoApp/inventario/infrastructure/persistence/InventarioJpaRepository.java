package com.example.conteoApp.inventario.infrastructure.persistence;

import com.example.conteoApp.inventario.domain.Inventario;
import com.example.conteoApp.inventario.domain.InventarioRepository;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface InventarioJpaRepository extends JpaRepository<Inventario, Long>, InventarioRepository {
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select i from Inventario i where i.id = :id")
    Optional<Inventario> findByIdForCount(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Inventario i where i.id = :id")
    Optional<Inventario> findByIdForUpdate(@Param("id") Long id);
}
