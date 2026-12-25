package com.example.conteoApp.service;

import com.example.conteoApp.model.Bodega;
import com.example.conteoApp.model.DetalleConteo;
import com.example.conteoApp.model.EstadoInventario;
import com.example.conteoApp.model.Inventario;
import com.example.conteoApp.model.ProductoSnapshot;
import com.example.conteoApp.model.Rack;
import com.example.conteoApp.model.RegistroConteo;
import com.example.conteoApp.model.StockItem;
import com.example.conteoApp.model.Ubicacion;
import com.example.conteoApp.exception.UbicacionYaContadaException;
import com.example.conteoApp.repository.InventarioJpaRepository;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Service
@Transactional
public class InventarioService {

    private final StockService stockService;
    private final BodegaService bodegaService;
    private final InventarioJpaRepository inventarioRepository;

    public InventarioService(
            StockService stockService,
            BodegaService bodegaService,
            InventarioJpaRepository inventarioRepository) {

        this.stockService = stockService;
        this.bodegaService = bodegaService;
        this.inventarioRepository = inventarioRepository;
    }

    /**
     * Crea un inventario utilizando una fotografía del Stock Actual.
     * Cada registro de stock se conserva como una línea independiente.
     */
    public synchronized Inventario crearInventario(String nombre) {

        if (nombre == null || nombre.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "El nombre del inventario es obligatorio."
            );
        }

        Inventario inventario = new Inventario();
        inventario.setNombre(nombre.trim());
        inventario.setFechaCreacion(LocalDateTime.now());
        inventario.setFechaInicio(LocalDateTime.now());
        inventario.setEstado(EstadoInventario.EN_EJECUCION);
        List<ProductoSnapshot> stockInicial = new ArrayList<>();

        for (StockItem item : stockService.listar()) {

            ProductoSnapshot snapshot = new ProductoSnapshot(
                    item.getId(),
                    item.getCodigoProducto(),
                    item.getNombreProducto(),
                    item.getFormato(),
                    item.getCantidad(),
                    item.getBodega(),
                    item.getLote(),
                    item.getUbicacion()
            );
            if (item.getProductoId() == null) {
                throw new IllegalStateException("El producto del stock no tiene identidad persistida.");
            }
            snapshot.setProductoId(item.getProductoId());
            snapshot.setInventario(inventario);

            stockInicial.add(snapshot);
        }

        inventario.setStockInicial(stockInicial);
        inventario.setRegistros(new ArrayList<>());
        return inventarioRepository.save(inventario);
    }

    public synchronized List<Inventario> listarInventarios() {
        return inventarioRepository.findAll();
    }

    public synchronized Inventario obtenerInventario(Long id) {

        Inventario inventario = inventarioRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Inventario no encontrado."));
        hidratarDetalles(inventario);
        return inventario;
    }

    /**
     * Registra un conteo físico dentro de un inventario.
     */
    public synchronized RegistroConteo registrarConteo(
            Long idInventario,
            RegistroConteo registro,
            boolean actualizarExistente) {

        Inventario inventario = obtenerInventario(idInventario);

        validarInventarioAbierto(inventario);
        validarRegistro(registro);
        // El formulario no es propietario del ID JPA; siempre se crea/actualiza
        // usando la entidad administrada por el repositorio y nunca un ID enviado.
        registro.setId(null);
        normalizarCamposUbicacion(registro);
        validarUbicacion(registro);
        validarDetalles(inventario, registro);

        RegistroConteo existente = inventario.getRegistros()
                .stream()
                .filter(r ->
                        Objects.equals(
                                r.getBodegaId(),
                                registro.getBodegaId()
                        )
                                && Objects.equals(
                                r.getRackId(),
                                registro.getRackId()
                        )
                                && Objects.equals(
                                r.getNivel(),
                                registro.getNivel()
                        )
                                && Objects.equals(
                                r.getFila(),
                                registro.getFila()
                        )
                                && Objects.equals(
                                r.getPosicion(),
                                registro.getPosicion()
                        )
                )
                .findFirst()
                .orElse(null);

        if (existente != null) {
            if (!actualizarExistente) {
                throw new UbicacionYaContadaException();
            }
            incorporarDetalles(existente, registro);
            existente.setFechaRegistro(LocalDateTime.now());
            return existente;
        }

        registro.setFechaRegistro(LocalDateTime.now());
        registro.setInventario(inventario);
        registro.getDetalles().forEach(detalle -> detalle.setConteo(registro));

        inventario.getRegistros().add(registro);

        return registro;
    }

    private void incorporarDetalles(RegistroConteo existente, RegistroConteo nuevo) {
        if (existente.getDetalles() == null) {
            existente.setDetalles(new ArrayList<>());
        }

        for (DetalleConteo detalleNuevo : nuevo.getDetalles()) {
            DetalleConteo detalleExistente = existente.getDetalles().stream()
                    .filter(detalle -> Objects.equals(detalle.getStockItemId(), detalleNuevo.getStockItemId()))
                    .filter(detalle -> normalizarLote(detalle.getLote()).equals(normalizarLote(detalleNuevo.getLote())))
                    .findFirst()
                    .orElse(null);

            if (detalleExistente == null) {
                detalleNuevo.setConteo(existente);
                existente.getDetalles().add(detalleNuevo);
                continue;
            }

            // Al volver a contar el mismo producto/lote se conserva la última cantidad ingresada.
            detalleExistente.setCantidadFisica(detalleNuevo.getCantidadFisica());
            detalleExistente.setFechaVencimiento(detalleNuevo.getFechaVencimiento());
            detalleExistente.setObservaciones(detalleNuevo.getObservaciones());
        }
    }

    private String normalizarLote(String lote) {
        return lote == null ? "" : lote.trim().toUpperCase(java.util.Locale.ROOT);
    }

    private void validarRegistro(RegistroConteo registro) {

        if (registro == null) {
            throw new IllegalArgumentException(
                    "El registro de conteo es obligatorio."
            );
        }

        if (registro.getBodegaId() == null) {
            throw new IllegalArgumentException(
                    "Debe seleccionar una bodega."
            );
        }

        if (registro.getDetalles() == null
                || registro.getDetalles().isEmpty()) {
            throw new IllegalArgumentException(
                    "Debe agregar al menos un producto al conteo."
            );
        }
    }

    private void normalizarCamposUbicacion(RegistroConteo registro) {
        registro.setNivel(textoONulo(registro.getNivel()));
        registro.setFila(textoONulo(registro.getFila()));
        registro.setPosicion(textoONulo(registro.getPosicion()));
    }

    private String textoONulo(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }

    /**
     * Valida la ubicación según la configuración de la bodega.
     */
    private void validarUbicacion(RegistroConteo registro) {

        Bodega bodega = bodegaService.obtenerBodega(
                registro.getBodegaId()
        );

        if (bodega == null) {
            throw new IllegalArgumentException(
                    "La bodega seleccionada no existe."
            );
        }

        // BODEGA SIN RACKS
        if (!bodega.isUtilizaRacks()) {

            if (registro.getRackId() != null
                    || registro.getNivel() != null) {
                throw new IllegalArgumentException(
                        "Esta bodega no utiliza racks ni niveles."
                );
            }

            List<Ubicacion> ubicaciones = bodega.getUbicaciones();

            if (ubicaciones == null || ubicaciones.isEmpty()) {
                registro.setFila(null);
                registro.setPosicion(null);
                return;
            }

            validarTexto(
                    registro.getFila(),
                    "Debe seleccionar una fila."
            );

            validarTexto(
                    registro.getPosicion(),
                    "Debe seleccionar una posición."
            );

            if (!existeUbicacion(
                    ubicaciones,
                    registro.getFila(),
                    registro.getPosicion())) {

                throw new IllegalArgumentException(
                        "La fila y posición no existen en esta bodega."
                );
            }

            return;
        }

        // BODEGA CON RACKS
        if (registro.getRackId() == null) {
            throw new IllegalArgumentException(
                    "Debe seleccionar un rack."
            );
        }

        Rack rack = bodegaService.obtenerRack(
                bodega,
                registro.getRackId()
        );

        if (rack == null) {
            throw new IllegalArgumentException(
                    "El rack seleccionado no existe."
            );
        }

        List<Ubicacion> ubicaciones = rack.getUbicaciones();

        if (ubicaciones == null || ubicaciones.isEmpty()) {
            registro.setNivel(null);
            registro.setFila(null);
            registro.setPosicion(null);
            return;
        }

        validarTexto(
                registro.getNivel(),
                "Debe seleccionar una ROW."
        );

        validarTexto(
                registro.getPosicion(),
                "Debe seleccionar una posición."
        );

        registro.setFila(registro.getNivel());

        boolean nivelValido = rack.getNiveles() != null
                && rack.getNiveles().stream()
                .anyMatch(n -> n != null
                        && Objects.equals(
                        n.getNumero(),
                        registro.getNivel()
                ));

        if (!nivelValido) {
            throw new IllegalArgumentException(
                    "La ROW seleccionada no existe en este rack."
            );
        }

        if (!existeUbicacion(
                ubicaciones,
                registro.getFila(),
                registro.getPosicion())) {

            throw new IllegalArgumentException(
                    "La ROW y posición indicadas no existen en este rack."
            );
        }
    }

    private boolean existeUbicacion(
            List<Ubicacion> ubicaciones,
            String fila,
            String posicion) {

        if (ubicaciones == null || ubicaciones.isEmpty()) {
            return false;
        }

        return ubicaciones.stream()
                .filter(Objects::nonNull)
                .anyMatch(u ->
                        Objects.equals(u.getFila(), fila)
                                && Objects.equals(u.getPosicion(), posicion)
                );
    }

    private void validarTexto(String valor, String mensaje) {

        if (valor == null || valor.trim().isEmpty()) {
            throw new IllegalArgumentException(mensaje);
        }
    }

    /**
     * Valida cada línea mediante stockItemId.
     * No utiliza el código como identificador porque puede repetirse.
     */
    private void validarDetalles(
            Inventario inventario,
            RegistroConteo registro) {

        for (DetalleConteo detalle : registro.getDetalles()) {

            if (detalle == null) {
                throw new IllegalArgumentException(
                        "Existe un producto vacío en el conteo."
                );
            }

            if (detalle.getStockItemId() == null) {
                throw new IllegalArgumentException(
                        "Debe seleccionar un registro de Stock Actual."
                );
            }

            if (detalle.getCantidadFisica() == null
                    || detalle.getCantidadFisica()
                    .compareTo(BigDecimal.ZERO) < 0) {

                throw new IllegalArgumentException(
                        "La cantidad física no puede ser negativa."
                );
            }

            ProductoSnapshot producto = inventario.getStockInicial()
                    .stream()
                    .filter(p -> Objects.equals(
                            p.getStockItemId(),
                            detalle.getStockItemId()
                    ))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException(
                            "El registro seleccionado no pertenece al "
                                    + "stock inicial de este inventario."
                    ));

            // Los datos identificadores provienen del snapshot.
            detalle.setCodigoProducto(producto.getCodigo());
            detalle.setNombreProducto(producto.getNombre());
            detalle.setFormato(producto.getFormato());
            detalle.setLote(producto.getLote());
            detalle.setSnapshotId(producto.getId());
        }
    }

    public synchronized Inventario cerrarInventario(Long idInventario) {

        Inventario inventario = obtenerInventario(idInventario);

        validarInventarioAbierto(inventario);

        inventario.setEstado(EstadoInventario.CERRADO);
        inventario.setFechaCierre(LocalDateTime.now());
        return inventario;
    }

    public synchronized void eliminarConteo(Long idInventario, Long idRegistro) {
        Inventario inventario = obtenerInventario(idInventario);
        validarInventarioAbierto(inventario);

        boolean eliminado = inventario.getRegistros().removeIf(
                registro -> Objects.equals(registro.getId(), idRegistro));
        if (!eliminado) {
            throw new IllegalArgumentException("El conteo ya no existe en este inventario.");
        }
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
    public synchronized double calcularAvance(Long idInventario) {

        Inventario inventario = obtenerInventario(idInventario);

        int totalUbicaciones = 0;

        for (Bodega bodega : bodegaService.listarBodegas()) {

            if (!bodega.isUtilizaRacks()) {

                if (bodega.getUbicaciones() != null) {
                    totalUbicaciones += bodega.getUbicaciones().size();
                }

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

        int ubicacionesContadas = inventario.getRegistros().size();

        return Math.min(100.0, (ubicacionesContadas * 100.0) / totalUbicaciones);
    }

    public synchronized void eliminarInventario(Long idInventario) {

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
