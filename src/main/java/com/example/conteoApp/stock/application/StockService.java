package com.example.conteoApp.stock.application;

import com.example.conteoApp.stock.domain.StockItem;
import com.example.conteoApp.stock.domain.StockPersistencePort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class StockService {
    private final StockPersistencePort stock;

    public StockService(StockPersistencePort stock) {
        this.stock = stock;
    }

    @Transactional(readOnly = true)
    public List<StockItem> listar() { return stock.listar(); }

    @Transactional(readOnly = true)
    public List<StockItem> buscar(String consulta) { return stock.buscar(consulta); }

    @Transactional(readOnly = true)
    public StockItem obtener(Long id) { return stock.obtener(id); }

    @Transactional
    public StockItem guardar(StockItem item) {
        validar(item);
        return stock.guardar(normalizar(item));
    }

    @Transactional
    public StockItem actualizar(Long id, StockItem item) {
        validar(item);
        StockItem actual = stock.obtener(id);
        if (actual == null) throw new IllegalArgumentException("El registro de stock ya no existe.");
        if (item.getBodega() == null) item.setBodega(actual.getBodega());
        if (item.getUbicacion() == null) item.setUbicacion(actual.getUbicacion());
        item.setId(id);
        return stock.actualizar(id, normalizar(item));
    }

    @Transactional
    public void reemplazarTodos(List<StockItem> nuevosItems) {
        if (nuevosItems == null) throw new IllegalArgumentException("La lista de stock no puede ser nula.");
        nuevosItems.forEach(this::validar);
        stock.reemplazarTodos(nuevosItems.stream().map(this::normalizar).toList());
    }

    @Transactional
    public boolean eliminar(Long id) { return stock.eliminar(id); }

    @Transactional
    public void eliminarTodos() { stock.eliminarTodos(); }

    @Transactional(readOnly = true)
    public int totalRegistros() { return stock.totalRegistros(); }

    private StockItem normalizar(StockItem item) {
        item.setCodigoProducto(item.getCodigoProducto().trim());
        item.setNombreProducto(item.getNombreProducto().trim());
        if (item.getLote() != null) item.setLote(item.getLote().trim());
        return item;
    }

    private void validar(StockItem item) {
        if (item == null) throw new IllegalArgumentException("El registro de stock no puede ser nulo.");
        if (item.getCodigoProducto() == null || item.getCodigoProducto().isBlank()) throw new IllegalArgumentException("El código del producto es obligatorio.");
        if (item.getNombreProducto() == null || item.getNombreProducto().isBlank()) throw new IllegalArgumentException("La descripción del producto es obligatoria.");
        if (item.getFormato() == null) throw new IllegalArgumentException("El formato del producto es obligatorio.");
        if (item.getCantidad() == null || item.getCantidad().signum() < 0) throw new IllegalArgumentException("La cantidad de stock debe ser igual o mayor que cero.");
    }
}
