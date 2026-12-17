
package com.example.conteoApp.service;

import com.example.conteoApp.model.Bodega;
import com.example.conteoApp.model.DetalleConteo;
import com.example.conteoApp.model.Inventario;
import com.example.conteoApp.model.Producto;
import com.example.conteoApp.model.ProductoSnapshot;
import com.example.conteoApp.model.Rack;
import com.example.conteoApp.model.RegistroConteo;
import com.example.conteoApp.model.EstadoInventario;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Gestiona las operaciones relacionadas con los inventarios físicos.
 *
 * Los datos se almacenan temporalmente en memoria mediante un Map.
 */
@Service
public class InventarioService {

    private final Map<Long, Inventario> inventarios = new LinkedHashMap<>();

    private Long siguienteId = 1L;
    private Long siguienteIdRegistro = 1L;

    private final ProductoService productoService;
    private final BodegaService bodegaService;

    /**
     * Constructor que recibe los servicios necesarios para gestionar
     * productos y bodegas.
     */
    public InventarioService(ProductoService productoService,
                             BodegaService bodegaService) {
        this.productoService = productoService;
        this.bodegaService = bodegaService;
    }

    /**
     * Crea un inventario nuevo y genera una copia del stock actual
     * de todos los productos registrados.
     */
    public Inventario crearInventario(String nombre) {

        if (nombre == null || nombre.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "El nombre del inventario es obligatorio."
            );
        }

        List<ProductoSnapshot> stockInicial = new ArrayList<>();

        // Copiar los productos actuales para conservar el stock inicial.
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
     * Devuelve todos los inventarios registrados.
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
    public RegistroConteo registrarConteo(Long idInventario,
                                          RegistroConteo registro) {

        Inventario inventario = obtenerInventario(idInventario);

        validarInventarioAbierto(inventario);
        validarRegistro(registro);
        validarUbicacion(registro);
        validarDetalles(inventario, registro);

        // Evitar registrar dos veces la misma ubicación.
        boolean ubicacionRegistrada = inventario.getRegistros().stream()
                .anyMatch(r ->
                        r.getBodegaId().equals(registro.getBodegaId())
                                && mismoValor(r.getRackId(), registro.getRackId())
                                && mismoValor(r.getNivel(), registro.getNivel())
                                && mismoValor(r.getPosicion(), registro.getPosicion())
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
     * Valida que el registro de conteo contenga la información básica.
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
     * Comprueba que la bodega, rack, nivel y posición existan.
     *
     * Si la bodega no utiliza racks, solamente se valida la bodega.
     */
    private void validarUbicacion(RegistroConteo registro) {

        Bodega bodega = bodegaService.obtenerBodega(
                registro.getBodegaId()
        );

        if (!bodega.isUtilizaRacks()) {

            if (registro.getRackId() != null
                    || registro.getNivel() != null
                    || registro.getPosicion() != null) {
                throw new IllegalArgumentException(
                        "Esta bodega no utiliza racks."
                );
            }

            return;
        }

        if (registro.getRackId() == null
                || registro.getNivel() == null
                || registro.getPosicion() == null) {
            throw new IllegalArgumentException(
                    "Debe indicar rack, nivel y posición."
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

        boolean nivelValido = rack.getNiveles().stream()
                .anyMatch(n -> n.getNumero().equals(registro.getNivel()));

        if (!nivelValido) {
            throw new IllegalArgumentException(
                    "El nivel seleccionado no existe."
            );
        }

        var nivel = rack.getNiveles().stream()
                .filter(n -> n.getNumero().equals(registro.getNivel()))
                .findFirst()
                .orElseThrow();

        if (registro.getPosicion() < 1
                || registro.getPosicion() > nivel.getCantidadPosiciones()) {
            throw new IllegalArgumentException(
                    "La posición indicada no existe en este nivel."
            );
        }
    }

    /**
     * Valida los productos ingresados y completa su nombre y formato
     * utilizando la copia inicial del inventario.
     */
    private void validarDetalles(Inventario inventario,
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
                    || detalle.getCantidadFisica().compareTo(BigDecimal.ZERO) < 0) {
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

            // Completar los datos del producto desde el snapshot.
            detalle.setCodigoProducto(producto.getCodigo());
            detalle.setNombreProducto(producto.getNombre());
            detalle.setFormato(producto.getFormato());
        }
    }

    /**
     * Compara dos valores permitiendo que ambos sean null.
     */
    private boolean mismoValor(Object valor1, Object valor2) {
        if (valor1 == null) {
            return valor2 == null;
        }

        return valor1.equals(valor2);
    }

    /**
     * Cierra un inventario y registra su fecha de finalización.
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
     * Considera cada bodega sin racks como una ubicación y cada
     * posición física de los racks como una ubicación independiente.
     */
    public double calcularAvance(Long idInventario) {

        Inventario inventario = obtenerInventario(idInventario);

        int totalUbicaciones = 0;

        for (Bodega bodega : bodegaService.listarBodegas()) {

            if (!bodega.isUtilizaRacks()) {
                totalUbicaciones++;
                continue;
            }

            for (Rack rack : bodega.getRacks()) {
                for (var nivel : rack.getNiveles()) {
                    totalUbicaciones += nivel.getCantidadPosiciones();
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
     * Elimina un inventario siempre que todavía esté en ejecución.
     */
    public void eliminarInventario(Long idInventario) {

        Inventario inventario = obtenerInventario(idInventario);

        validarInventarioAbierto(inventario);

        inventarios.remove(idInventario);
    }
}
