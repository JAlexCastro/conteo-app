package com.example.conteoApp.stock.domain;

import com.example.conteoApp.stock.domain.StockItem;

import java.util.List;

public interface StockPersistencePort {
    List<StockItem> listar();
    List<StockItem> buscar(String consulta);
    StockItem obtener(Long id);
    StockItem guardar(StockItem item);
    StockItem actualizar(Long id, StockItem item);
    void reemplazarTodos(List<StockItem> items);
    /** Elimina la línea y, si era la última de su producto, también el producto. Devuelve si se eliminó el producto. */
    boolean eliminar(Long id);
    void eliminarTodos();
    int totalRegistros();
}
