package com.example.conteoApp.inventario.application;

import com.example.conteoApp.inventario.domain.EstadoInventario;
import com.example.conteoApp.inventario.domain.Inventario;
import com.example.conteoApp.inventario.domain.ProductoSnapshot;
import com.example.conteoApp.stock.domain.StockItem;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Component
public class InventarioFactory {
    public Inventario crear(String nombre, List<StockItem> existencias) {
        LocalDateTime ahora = LocalDateTime.now();
        Inventario inventario = new Inventario();
        inventario.setNombre(nombre.trim());
        inventario.setFechaCreacion(ahora);
        inventario.setFechaInicio(ahora);
        inventario.setEstado(EstadoInventario.EN_EJECUCION);

        List<ProductoSnapshot> snapshots = new ArrayList<>(existencias.size());
        for (StockItem item : existencias) {
            if (item.getProductoId() == null) {
                throw new IllegalStateException("El producto del stock no tiene identidad persistida.");
            }
            ProductoSnapshot snapshot = new ProductoSnapshot(item.getId(), item.getCodigoProducto(),
                    item.getNombreProducto(), item.getFormato(), item.getCantidad(), item.getBodega(),
                    item.getLote(), item.getUbicacion());
            snapshot.setProductoId(item.getProductoId());
            snapshot.setInventario(inventario);
            snapshots.add(snapshot);
        }
        inventario.setStockInicial(snapshots);
        inventario.setRegistros(new ArrayList<>());
        return inventario;
    }
}
