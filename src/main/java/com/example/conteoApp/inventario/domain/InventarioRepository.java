package com.example.conteoApp.inventario.domain;

import java.util.List;
import java.util.Optional;

public interface InventarioRepository {
    Inventario save(Inventario inventario);
    List<Inventario> findAll();
    Optional<Inventario> findById(Long id);
    Optional<Inventario> findByIdForCount(Long id);
    Optional<Inventario> findByIdForUpdate(Long id);
    void delete(Inventario inventario);
}
