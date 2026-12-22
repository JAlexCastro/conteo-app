
package com.example.conteoApp.service;

import com.example.conteoApp.model.Formato;
import com.example.conteoApp.model.Producto;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class ProductoService {

    /*
     * LinkedHashMap conserva el orden de inserción de los productos.
     * La clave del mapa corresponde al código del producto.
     */
    private final Map<String, Producto> productos = new LinkedHashMap<>();

    /*
     * Constructor.
     * Carga algunos productos iniciales para facilitar las pruebas.
     */
    public ProductoService() {

        productos.put("1804007",
                new Producto(
                        "1804007",
                        "Harina de Trigo",
                        Formato.KG,
                        new BigDecimal("500")
                )
        );

        productos.put("1804010",
                new Producto(
                        "1804010",
                        "Aceite Vegetal",
                        Formato.LT,
                        new BigDecimal("240")
                )
        );

        productos.put("1804021",
                new Producto(
                        "1804021",
                        "Leche Entera",
                        Formato.LT,
                        new BigDecimal("360")
                )
        );

        productos.put("1804055",
                new Producto(
                        "1804055",
                        "Azúcar Granulada",
                        Formato.KG,
                        new BigDecimal("1000")
                )
        );
    }

    /*
     * Devuelve todos los productos registrados.
     * Se entrega una copia de la lista para evitar modificar
     * directamente la colección interna.
     */
    public synchronized List<Producto> listar() {

        return new ArrayList<>(productos.values());
    }

    /*
     * Busca productos por código o nombre.
     * La búsqueda no distingue entre mayúsculas y minúsculas.
     */
    public synchronized List<Producto> buscar(String texto) {

        if (texto == null || texto.isBlank()) {
            return listar();
        }

        String criterio = texto.trim().toLowerCase(java.util.Locale.ROOT);

        return productos.values()
                .stream()
                .filter(producto ->
                        producto.getCodigo() != null
                                && producto.getCodigo()
                                .toLowerCase(java.util.Locale.ROOT)
                                .contains(criterio)
                                ||
                                producto.getNombre() != null
                                        && producto.getNombre()
                                        .toLowerCase(java.util.Locale.ROOT)
                                        .contains(criterio)
                )
                .toList();
    }

    /*
     * Obtiene un producto por su código.
     * Devuelve null cuando el producto no existe.
     */
    public synchronized Producto obtener(String codigo) {

        if (codigo == null || codigo.isBlank()) {
            return null;
        }

        return productos.get(codigo.trim());
    }

    /*
     * Registra un producto nuevo.
     * No permite sobrescribir un código existente.
     */
    public synchronized void guardar(Producto producto) {

        guardar(producto, null);
    }

    /*
     * Guarda un producto nuevo o actualiza uno existente.
     *
     * codigoOriginal:
     * - null o vacío: corresponde a un registro nuevo.
     * - con valor: corresponde a una edición.
     *
     * Si el código cambia durante la edición, elimina la clave
     * anterior y guarda el producto con el nuevo código.
     */
    public synchronized void guardar(
            Producto producto,
            String codigoOriginal
    ) {

        validarProducto(producto);

        String codigo = producto.getCodigo().trim();

        String codigoAnterior = codigoOriginal == null
                ? ""
                : codigoOriginal.trim();

        boolean esEdicion = !codigoAnterior.isBlank();

        // Evita duplicados al registrar o cambiar el código.
        if (productos.containsKey(codigo)
                && !codigo.equals(codigoAnterior)) {

            throw new IllegalArgumentException(
                    "Ya existe un producto con el código " + codigo
            );
        }

        // Si se está editando y cambió el código,
        // elimina el registro anterior.
        if (esEdicion && !codigoAnterior.equals(codigo)) {

            if (!productos.containsKey(codigoAnterior)) {
                throw new IllegalArgumentException(
                        "No se encontró el producto original para editar."
                );
            }

            productos.remove(codigoAnterior);
        }

        producto.setCodigo(codigo);
        producto.setNombre(producto.getNombre().trim());

        productos.put(codigo, producto);
    }

    /*
     * Elimina un producto por su código.
     * Devuelve true si se eliminó correctamente.
     */
    public synchronized boolean eliminar(String codigo) {

        if (codigo == null || codigo.isBlank()) {
            return false;
        }

        return productos.remove(codigo.trim()) != null;
    }

    /*
     * Elimina todos los productos del stock actual.
     */
    public synchronized void eliminarTodos() {

        productos.clear();
    }

    /*
     * Reemplaza todos los productos actuales por una nueva lista.
     *
     * Este método se utiliza en la importación Excel.
     * Primero valida todos los productos y comprueba que no existan
     * códigos duplicados. Solo después reemplaza el contenido actual.
     */
    public synchronized void reemplazarTodos(List<Producto> nuevosProductos) {

        if (nuevosProductos == null || nuevosProductos.isEmpty()) {
            throw new IllegalArgumentException(
                    "El archivo no contiene productos para importar."
            );
        }

        Map<String, Producto> nuevosRegistros = new LinkedHashMap<>();

        // Validar toda la lista antes de modificar el stock actual.
        for (Producto producto : nuevosProductos) {

            validarProducto(producto);

            String codigo = producto.getCodigo().trim();

            if (nuevosRegistros.containsKey(codigo)) {
                throw new IllegalArgumentException(
                        "El archivo contiene el código duplicado: " + codigo
                );
            }

            producto.setCodigo(codigo);
            producto.setNombre(producto.getNombre().trim());

            nuevosRegistros.put(codigo, producto);
        }

        // Reemplazo completo después de validar todos los registros.
        productos.clear();
        productos.putAll(nuevosRegistros);
    }

    /*
     * Valida los datos obligatorios de un producto.
     */
    private void validarProducto(Producto producto) {

        if (producto == null) {
            throw new IllegalArgumentException(
                    "El producto no puede estar vacío."
            );
        }

        if (producto.getCodigo() == null
                || producto.getCodigo().isBlank()) {

            throw new IllegalArgumentException(
                    "El código del producto es obligatorio."
            );
        }

        if (producto.getNombre() == null
                || producto.getNombre().isBlank()) {

            throw new IllegalArgumentException(
                    "La descripción del producto es obligatoria."
            );
        }

        if (producto.getFormato() == null) {
            throw new IllegalArgumentException(
                    "Debes seleccionar un formato."
            );
        }

        if (producto.getCantidad() == null) {
            throw new IllegalArgumentException(
                    "El stock del producto es obligatorio."
            );
        }

        if (producto.getCantidad().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "El stock no puede ser negativo."
            );
        }
    }

    /*
     * Devuelve la cantidad total de productos registrados.
     */
    public synchronized int totalProductos() {
        return productos.size();
    }

    public synchronized BigDecimal cantidadTotal() {
        return productos.values().stream()
                .map(Producto::getCantidad)
                .filter(cantidad -> cantidad != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
