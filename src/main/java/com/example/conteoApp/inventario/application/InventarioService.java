package com.example.conteoApp.inventario.application;
import com.example.conteoApp.bodega.application.BodegaService;
import com.example.conteoApp.stock.application.StockService;

import com.example.conteoApp.bodega.domain.Bodega;
import com.example.conteoApp.conteo.domain.DetalleConteo;
import com.example.conteoApp.inventario.domain.EstadoInventario;
import com.example.conteoApp.inventario.domain.Inventario;
import com.example.conteoApp.inventario.domain.ProductoSnapshot;
import com.example.conteoApp.bodega.domain.Rack;
import com.example.conteoApp.conteo.domain.RegistroConteo;
import com.example.conteoApp.stock.domain.StockItem;
import com.example.conteoApp.bodega.domain.Ubicacion;
import com.example.conteoApp.inventario.domain.InventarioRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.context.ApplicationEventPublisher;
import com.example.conteoApp.inventario.domain.event.InventarioCreadoEvent;
import com.example.conteoApp.inventario.domain.event.InventarioCerradoEvent;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
@Transactional
public class InventarioService {

    private final StockService stockService;
    private final BodegaService bodegaService;
    private final InventarioRepository inventarioRepository;
    private final InventarioFactory inventarioFactory;
    private final ApplicationEventPublisher events;
    public InventarioService(
            StockService stockService,
            BodegaService bodegaService,
            InventarioRepository inventarioRepository,
            InventarioFactory inventarioFactory,
            ApplicationEventPublisher events) {

        this.stockService = stockService;
        this.bodegaService = bodegaService;
        this.inventarioRepository = inventarioRepository;
        this.inventarioFactory = inventarioFactory;
        this.events = events;
    }

    /**
     * Crea un inventario utilizando una fotografía del Stock Actual.
     * Cada registro de stock se conserva como una línea independiente.
     */
    public Inventario crearInventario(String nombre) {

        if (nombre == null || nombre.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "El nombre del inventario es obligatorio."
            );
        }

        Inventario creado = inventarioRepository.save(inventarioFactory.crear(nombre, stockService.listar()));
        events.publishEvent(new InventarioCreadoEvent(creado.getId(), creado.getNombre()));
        return creado;
    }

    public List<Inventario> listarInventarios() {
        return inventarioRepository.findAll();
    }

    public Inventario obtenerInventario(Long id) {

        Inventario inventario = inventarioRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Inventario no encontrado."));
        hidratarDetalles(inventario);
        return inventario;
    }

    public Optional<Inventario> obtenerParaConteo(Long id) {
        return inventarioRepository.findByIdForCount(id).map(inventario -> {
            hidratarDetalles(inventario);
            return inventario;
        });
    }

    public Inventario cerrarInventario(Long idInventario) {

        Inventario inventario = inventarioRepository.findByIdForUpdate(idInventario)
                .orElseThrow(() -> new IllegalArgumentException("Inventario no encontrado."));
        hidratarDetalles(inventario);

        validarInventarioAbierto(inventario);

        inventario.setEstado(EstadoInventario.CERRADO);
        inventario.setFechaCierre(LocalDateTime.now());
        events.publishEvent(new InventarioCerradoEvent(inventario.getId()));
        return inventario;
    }

    private void validarInventarioAbierto(Inventario inventario) {

        if (inventario.getEstado() != EstadoInventario.EN_EJECUCION) {
            throw new IllegalStateException(
                    "El inventario no se encuentra en ejecución."
            );
        }
    }

    /**
     * Calcula el porcentaje de ubicaciones que ya tienen un conteo.
     */
    public double calcularAvance(Long idInventario) {

        Inventario inventario = obtenerInventario(idInventario);

        int totalUbicaciones = 0;

        for (Bodega bodega : bodegaService.listarBodegas()) {

            // Las bodegas sin racks guardan a piso: no tienen un total de ubicaciones por contar.
            if (!bodega.isUtilizaRacks()) {
                continue;
            }

            if (bodega.getRacks() == null) {
                continue;
            }

            for (Rack rack : bodega.getRacks()) {

                if (rack.getUbicaciones() != null) {
                    totalUbicaciones += rack.getUbicaciones().size();
                }
            }
        }

        if (totalUbicaciones == 0) {
            return 0;
        }

        long ubicacionesContadas = inventario.getRegistros().stream()
                .filter(registro -> registro.getRackId() != null).count();

        return Math.min(100.0, (ubicacionesContadas * 100.0) / totalUbicaciones);
    }

    public void eliminarInventario(Long idInventario) {

        Inventario inventario = obtenerInventario(idInventario);

        validarInventarioAbierto(inventario);

        inventarioRepository.delete(inventario);
    }

    private void hidratarDetalles(Inventario inventario) {
        if (inventario.getRegistros() == null || inventario.getStockInicial() == null) return;
        for (RegistroConteo registro : inventario.getRegistros()) {
            if (registro.getDetalles() == null) continue;
            for (DetalleConteo detalle : registro.getDetalles()) {
                ProductoSnapshot snapshot = inventario.getStockInicial().stream()
                        .filter(item -> Objects.equals(item.getId(), detalle.getSnapshotId()))
                        .findFirst().orElse(null);
                if (snapshot != null) {
                    detalle.setStockItemId(snapshot.getStockItemId());
                    detalle.setCodigoProducto(snapshot.getCodigo());
                    detalle.setNombreProducto(snapshot.getNombre());
                    detalle.setFormato(snapshot.getFormato());
                }
            }
        }
    }
}
