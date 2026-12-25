package com.example.conteoApp.repository;

import com.example.conteoApp.model.Inventario;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InventarioJpaRepository extends JpaRepository<Inventario, Long> { }
