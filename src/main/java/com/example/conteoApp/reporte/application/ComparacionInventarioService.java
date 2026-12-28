package com.example.conteoApp.reporte.application;

import com.example.conteoApp.bodega.application.BodegaService;
import com.example.conteoApp.bodega.domain.Bodega;
import com.example.conteoApp.bodega.domain.Rack;
import com.example.conteoApp.conteo.domain.DetalleConteo;
import com.example.conteoApp.conteo.domain.RegistroConteo;
import com.example.conteoApp.inventario.application.InventarioService;
import com.example.conteoApp.inventario.domain.Inventario;
import com.example.conteoApp.inventario.domain.ProductoSnapshot;
import com.example.conteoApp.reporte.domain.ComparacionStockItem;
import com.example.conteoApp.reporte.domain.ConteoProducto;
import com.example.conteoApp.usuario.domain.UsuarioEntity;
import com.example.conteoApp.usuario.domain.UsuarioRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

/**
 * Compara el stock inicial (snapshot) de cada producto con la suma de sus conteos.
 * No consulta el Stock Actual: sus cambios no afectan a inventarios ya creados.
 */
@Service
public class ComparacionInventarioService {
    private final InventarioService inventarioService;
    private final BodegaService bodegaService;
    private final UsuarioRepository usuarioRepository;

    public ComparacionInventarioService(InventarioService inventarioService, BodegaService bodegaService,
                                        UsuarioRepository usuarioRepository) {
        this.inventarioService = inventarioService;
        this.bodegaService = bodegaService;
        this.usuarioRepository = usuarioRepository;
    }

    public List<ComparacionStockItem> comparar(Long inventarioId) {
        Inventario inventario = inventarioService.obtenerInventario(inventarioId);

        Map<Long, String> usuarios = new HashMap<>();
        for (UsuarioEntity usuario : usuarioRepository.buscarTodos()) {
            usuarios.put(usuario.getId(), usuario.getUsername());
        }
        Map<Long, Bodega> bodegas = new HashMap<>();
        for (Bodega bodega : bodegaService.listarBodegas()) {
            bodegas.put(bodega.getId(), bodega);
        }

        // Suma las líneas del Excel que corresponden al mismo producto.
        Map<String, Acumulado> productos = new LinkedHashMap<>();
        Map<Long, Acumulado> productoPorLinea = new HashMap<>();
        for (ProductoSnapshot linea : inventario.getStockInicial()) {
            Acumulado producto = productos.computeIfAbsent(linea.claveProducto(), clave -> new Acumulado(linea));
            producto.stock = producto.stock.add(linea.getCantidadInicial());
            productoPorLinea.put(linea.getId(), producto);
        }

        // Suma lo contado en cada ubicación, conservando quién y dónde lo contó.
        for (RegistroConteo registro : inventario.getRegistros()) {
            Bodega bodega = bodegas.get(registro.getBodegaId());
            String usuario = registro.getUserId() == null ? null : usuarios.get(registro.getUserId());
            for (DetalleConteo detalle : registro.getDetalles()) {
                Acumulado producto = productoPorLinea.get(detalle.getSnapshotId());
                if (producto == null) continue;
                producto.conteos.add(new ConteoProducto(detalle.getCantidadFisica(), detalle.getLote(),
                        usuario == null ? "Sin usuario" : usuario,
                        bodega == null ? "No disponible" : bodega.getNombre(),
                        ubicacion(registro, bodega)));
            }
        }

        List<ComparacionStockItem> resultado = new ArrayList<>();
        for (Acumulado producto : productos.values()) {
            ProductoSnapshot linea = producto.linea;
            resultado.add(new ComparacionStockItem(linea.getCodigo(), linea.getNombre(), linea.getFormato(),
                    linea.getLote(), producto.stock, producto.conteos));
        }
        resultado.sort(Comparator.comparing(ComparacionStockItem::getCodigo, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(ComparacionStockItem::getLoteVisible, String.CASE_INSENSITIVE_ORDER));
        return resultado;
    }

    private String ubicacion(RegistroConteo registro, Bodega bodega) {
        StringJoiner texto = new StringJoiner(" · ");
        Rack rack = bodegaService.obtenerRack(bodega, registro.getRackId());
        if (rack != null) texto.add("Rack " + rack.getCodigo());
        if (registro.getFila() != null) texto.add("ROW " + registro.getFila());
        if (registro.getPosicion() != null) texto.add("Pos. " + registro.getPosicion());
        return texto.length() == 0 ? null : texto.toString();
    }

    private static final class Acumulado {
        private final ProductoSnapshot linea;
        private final List<ConteoProducto> conteos = new ArrayList<>();
        private BigDecimal stock = BigDecimal.ZERO;

        private Acumulado(ProductoSnapshot linea) { this.linea = linea; }
    }
}
