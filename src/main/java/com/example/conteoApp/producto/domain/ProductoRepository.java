package com.example.conteoApp.producto.domain;

import java.util.List;
import java.util.Optional;

public interface ProductoRepository {
    List<Producto> buscarActivos(String consulta);
    Optional<Producto> buscarPorId(Long id);
    boolean existeOtroConCodigo(String codigo, Long id);
    Producto guardar(Producto producto);
}
