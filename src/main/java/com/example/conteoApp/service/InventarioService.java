
package com.example.conteoApp.service;

import com.example.conteoApp.model.Bodega;
import com.example.conteoApp.model.DetalleConteo;
import com.example.conteoApp.model.Inventario;
import com.example.conteoApp.model.Producto;
import com.example.conteoApp.model.ProductoSnapshot;
import com.example.conteoApp.model.Rack;
import com.example.conteoApp.model.RegistroConteo;
import com.example.conteoApp.model.Ubicacion;
import com.example.conteoApp.model.EstadoInventario;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class InventarioService {

    private final Map<Long, Inventario> inventarios = new LinkedHashMap<>();

    private Long siguienteId = 1L;
    private Long siguienteIdRegistro = 1L;

    private final ProductoService productoService;
    private final BodegaService bodegaService;

    public InventarioService(
            ProductoService productoService,
            BodegaService bodegaService) {

        this.productoService = productoService;
        this.bodegaService = bodegaService;
    }

    /**
     * Crea un inventario y genera una copia del stock actual.
     */
    public Inventario crearInventario(String nombre) {

        if (nombre == null || nombre.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "El nombre del inventario es obligatorio."
            );
        }

        List<ProductoSnapshot> stockInicial = new ArrayList<>();

        for (Producto producto : productoService.listar()) {

            ProductoSnapshot snapshot = new ProductoSnapshot(
                    producto.getCodigo(),
                    producto.getNombre(),
                    producto.getFormato(),
                    producto.getCantidad()
            );

            stockInicial.add(snapshot);
        }

        Inventario inventario = new Inventario();

        inventario.setId(siguienteId++);
        inventario.setNombre(nombre.trim());
        inventario.setFechaCreacion(LocalDateTime.now());
        inventario.setFechaInicio(LocalDateTime.now());
        inventario.setEstado(EstadoInventario.EN_EJECUCION);
        inventario.setStockInicial(stockInicial);
        inventario.setRegistros(new ArrayList<>());

        inventarios.put(inventario.getId(), inventario);

        return inventario;
    }

    /**
     * Devuelve todos los inventarios.
     */
    public List<Inventario> listarInventarios() {
        return new ArrayList<>(inventarios.values());
    }

    /**
     * Busca un inventario por su identificador.
     */
    public Inventario obtenerInventario(Long id) {

        Inventario inventario = inventarios.get(id);

        if (inventario == null) {
            throw new IllegalArgumentException(
                    "Inventario no encontrado."
            );
        }

        return inventario;
    }

    /**
     * Registra un conteo físico dentro de un inventario.
     */
    public RegistroConteo registrarConteo(
            Long idInventario,
            RegistroConteo registro) {

        Inventario inventario = obtenerInventario(idInventario);

        validarInventarioAbierto(inventario);
        validarRegistro(registro);
        validarUbicacion(registro);
        validarDetalles(inventario, registro);

        // Evitar registrar dos veces la misma ubicación.
        boolean ubicacionRegistrada = inventario.getRegistros().stream()
                .anyMatch(r ->
                        Objects.equals(r.getBodegaId(), registro.getBodegaId())
                                && Objects.equals(r.getRackId(), registro.getRackId())
                                && Objects.equals(r.getNivel(), registro.getNivel())
                                && Objects.equals(r.getFila(), registro.getFila())
                                && Objects.equals(r.getPosicion(), registro.getPosicion())
                );

        if (ubicacionRegistrada) {
            throw new IllegalArgumentException(
                    "Esta ubicación ya tiene un conteo registrado."
            );
        }

        registro.setId(siguienteIdRegistro++);
        registro.setFechaRegistro(LocalDateTime.now());

        inventario.getRegistros().add(registro);

        return registro;
    }

    /**
     * Valida la información básica del registro.
     */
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

    /**
     * Comprueba que la ubicación exista en la configuración de la bodega.
     *
     * Bodega sin racks:
     * valida fila y posición contra las ubicaciones de la bodega.
     *
     * Bodega con racks:
     * valida rack, nivel, fila y posición.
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

            // Bodega sin ubicaciones: conteo directo.
            if (ubicaciones == null || ubicaciones.isEmpty()) {

                registro.setFila(null);
                registro.setPosicion(null);
                return;
            }

            validarTexto(registro.getFila(), "Debe seleccionar una fila.");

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

        // Rack sin ubicaciones físicas configuradas.
        if (ubicaciones == null || ubicaciones.isEmpty()) {
            registro.setNivel(null);
            registro.setFila(null);
            registro.setPosicion(null);
            return;
        }

        validarTexto(registro.getNivel(), "Debe seleccionar una ROW.");

        validarTexto(registro.getPosicion(), "Debe seleccionar una posición.");

        // La ROW y la fila representan el mismo identificador.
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


    /**
     * Comprueba si existe una combinación de fila y posición.
     */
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

    /**
     * Comprueba que un campo de texto no esté vacío.
     */
    private void validarTexto(String valor, String mensaje) {

        if (valor == null || valor.trim().isEmpty()) {
            throw new IllegalArgumentException(mensaje);
        }
    }

    /**
     * Valida los productos y completa sus datos desde el stock inicial.
     */
    private void validarDetalles(
            Inventario inventario,
            RegistroConteo registro) {

        for (DetalleConteo detalle : registro.getDetalles()) {

            if (detalle.getCodigoProducto() == null
                    || detalle.getCodigoProducto().trim().isEmpty()) {

                throw new IllegalArgumentException(
                        "El código del producto es obligatorio."
                );
            }

            if (detalle.getLote() == null
                    || detalle.getLote().trim().isEmpty()) {

                throw new IllegalArgumentException(
                        "El lote del producto es obligatorio."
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
                    .filter(p -> p.getCodigo().equalsIgnoreCase(
                            detalle.getCodigoProducto().trim()
                    ))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException(
                            "El producto con código "
                                    + detalle.getCodigoProducto()
                                    + " no pertenece al stock inicial."
                    ));

            detalle.setCodigoProducto(producto.getCodigo());
            detalle.setNombreProducto(producto.getNombre());
            detalle.setFormato(producto.getFormato());
        }
    }

    /**
     * Cierra un inventario.
     */
    public Inventario cerrarInventario(Long idInventario) {

        Inventario inventario = obtenerInventario(idInventario);

        validarInventarioAbierto(inventario);

        inventario.setEstado(EstadoInventario.CERRADO);
        inventario.setFechaCierre(LocalDateTime.now());

        return inventario;
    }

    /**
     * Comprueba que el inventario siga en ejecución.
     */
    private void validarInventarioAbierto(Inventario inventario) {

        if (inventario.getEstado() != EstadoInventario.EN_EJECUCION) {
            throw new IllegalStateException(
                    "El inventario no se encuentra en ejecución."
            );
        }
    }

    /**
     * Calcula el porcentaje de ubicaciones que ya tienen un conteo.
     *
     * Cuenta las ubicaciones configuradas en cada bodega o rack.
     */
    public double calcularAvance(Long idInventario) {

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

        return (ubicacionesContadas * 100.0) / totalUbicaciones;
    }

    /**
     * Elimina un inventario mientras esté en ejecución.
     */
    public void eliminarInventario(Long idInventario) {

        Inventario inventario = obtenerInventario(idInventario);

        validarInventarioAbierto(inventario);

        inventarios.remove(idInventario);
    }
}
