
package com.example.conteoApp.service;

import com.example.conteoApp.model.StockItem;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class StockService {

    private final Map<Long, StockItem> stock =
            new LinkedHashMap<>();

    private final AtomicLong siguienteId =
            new AtomicLong(1);

    public synchronized List<StockItem> listar() {
        return new ArrayList<>(stock.values());
    }

    public synchronized List<StockItem> buscar(String consulta) {

        if (consulta == null || consulta.isBlank()) {
            return listar();
        }

        String texto = consulta.trim().toLowerCase(Locale.ROOT);

        return stock.values().stream()
                .filter(item ->
                        item.getCodigoProducto() != null
                                && item.getCodigoProducto()
                                .toLowerCase(Locale.ROOT)
                                .contains(texto)
                                ||
                                item.getNombreProducto() != null
                                        && item.getNombreProducto()
                                        .toLowerCase(Locale.ROOT)
                                        .contains(texto)
                )
                .toList();
    }

    public synchronized StockItem obtener(Long id) {
        return stock.get(id);
    }

    public synchronized StockItem guardar(StockItem item) {

        validar(item);

        if (item.getId() == null) {
            item.setId(siguienteId.getAndIncrement());
        }

        stock.put(item.getId(), item);

        return item;
    }

    public synchronized StockItem actualizar(Long id, StockItem item) {
        if (id == null || !stock.containsKey(id)) {
            throw new IllegalArgumentException("El registro de stock ya no existe.");
        }
        validar(item);
        StockItem existente = stock.get(id);
        if (item.getBodega() == null) item.setBodega(existente.getBodega());
        if (item.getUbicacion() == null) item.setUbicacion(existente.getUbicacion());
        item.setId(id);
        item.setCodigoProducto(item.getCodigoProducto().trim());
        item.setNombreProducto(item.getNombreProducto().trim());
        if (item.getLote() != null) item.setLote(item.getLote().trim());
        stock.put(id, item);
        return item;
    }

    public synchronized void reemplazarTodos(
            List<StockItem> nuevosItems) {

        if (nuevosItems == null) {
            throw new IllegalArgumentException(
                    "La lista de stock no puede ser nula.");
        }

        // Validar todo antes de modificar el stock existente.
        for (StockItem item : nuevosItems) {
            validar(item);
        }

        Map<Long, StockItem> nuevoStock =
                new LinkedHashMap<>();

        long nuevoId = 1;

        for (StockItem item : nuevosItems) {

            item.setId(nuevoId);

            nuevoStock.put(nuevoId, item);

            nuevoId++;
        }

        stock.clear();
        stock.putAll(nuevoStock);

        siguienteId.set(nuevoId);
    }

    public synchronized void eliminar(Long id) {
        stock.remove(id);
    }

    public synchronized void eliminarTodos() {
        stock.clear();
        siguienteId.set(1);
    }

    public synchronized int totalRegistros() {
        return stock.size();
    }

    private void validar(StockItem item) {

        if (item == null) {
            throw new IllegalArgumentException(
                    "El registro de stock no puede ser nulo.");
        }

        if (item.getCodigoProducto() == null
                || item.getCodigoProducto().isBlank()) {

            throw new IllegalArgumentException(
                    "El código del producto es obligatorio.");
        }

        if (item.getNombreProducto() == null
                || item.getNombreProducto().isBlank()) {

            throw new IllegalArgumentException(
                    "La descripción del producto es obligatoria.");
        }

        if (item.getFormato() == null) {
            throw new IllegalArgumentException("El formato del producto es obligatorio.");
        }

        if (item.getCantidad() == null || item.getCantidad().signum() < 0) {
            throw new IllegalArgumentException("La cantidad de stock debe ser igual o mayor que cero.");
        }
    }
}
