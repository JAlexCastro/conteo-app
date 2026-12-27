package com.example.conteoApp.bodega.domain;

import java.util.List;
import java.util.Optional;

public interface BodegaRepository {
    List<Bodega> buscarTodos();
    Optional<Bodega> buscarPorId(Long id);
    Bodega guardar(Bodega bodega);
    List<Bodega> guardarTodos(List<Bodega> bodegas);
    void eliminar(Bodega bodega);
    void eliminarTodos();
    long contarConteosBodega(Long id);
    long contarConteosRack(Long id);
    long contarConteosUbicacionDirecta(Long bodega, String fila, String posicion);
    long contarConteosUbicacionRack(Long bodega, Long rack, String fila, String posicion);
}
