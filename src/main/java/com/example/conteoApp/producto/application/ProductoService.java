package com.example.conteoApp.producto.application;

import com.example.conteoApp.producto.domain.Producto;
import com.example.conteoApp.producto.domain.ProductoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@Transactional
public class ProductoService {
    private final ProductoRepository productos;

    public ProductoService(ProductoRepository productos) { this.productos = productos; }

    @Transactional(readOnly = true)
    public List<Producto> buscar(String consulta) {
        return productos.buscarActivos(consulta == null ? "" : consulta.trim());
    }

    @Transactional(readOnly = true)
    public Producto obtener(Long id) {
        return productos.buscarPorId(id).orElseThrow(() -> new IllegalArgumentException("Producto no encontrado."));
    }

    public Producto crear(String codigo, String nombre, com.example.conteoApp.producto.domain.Formato formato) {
        String codigoNormalizado = normalizar(codigo, "El código del producto es obligatorio.");
        String nombreNormalizado = normalizar(nombre, "El nombre del producto es obligatorio.");
        if (formato == null) throw new IllegalArgumentException("El formato del producto es obligatorio.");
        if (productos.existeConCodigo(codigoNormalizado)) {
            throw new IllegalArgumentException("Ya existe un producto con ese código.");
        }
        return productos.crear(codigoNormalizado, nombreNormalizado, formato);
    }

    public void eliminar(Long id) {
        Producto producto = obtener(id);
        if (productos.tieneStock(id)) {
            throw new IllegalArgumentException("El producto " + producto.codigo()
                    + " tiene stock. Elimínalo primero desde Stock actual.");
        }
        productos.eliminar(id);
    }

    public Producto actualizar(Long id, String codigo, String nombre, com.example.conteoApp.producto.domain.Formato formato) {
        Producto actual = obtener(id);
        String codigoNormalizado = normalizar(codigo, "El código del producto es obligatorio.");
        String nombreNormalizado = normalizar(nombre, "El nombre del producto es obligatorio.");
        if (formato == null) throw new IllegalArgumentException("El formato del producto es obligatorio.");
        if (productos.existeOtroConCodigo(codigoNormalizado, id)) {
            throw new IllegalArgumentException("Ya existe otro producto con ese código.");
        }
        return productos.guardar(new Producto(actual.id(), codigoNormalizado, nombreNormalizado,
                formato, actual.creadoEn(), actual.activo()));
    }

    private String normalizar(String value, String message) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(message);
        return value.trim().toUpperCase(Locale.ROOT);
    }
}
