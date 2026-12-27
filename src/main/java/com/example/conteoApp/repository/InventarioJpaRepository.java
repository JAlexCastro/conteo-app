package com.example.conteoApp.repository;

import com.example.conteoApp.model.Inventario;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface InventarioJpaRepository extends JpaRepository<Inventario, Long> {
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select i from Inventario i where i.id = :id")
    Optional<Inventario> findByIdForCount(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Inventario i where i.id = :id")
    Optional<Inventario> findByIdForUpdate(@Param("id") Long id);
}
