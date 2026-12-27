package com.example.conteoApp.reporte.application;
import com.example.conteoApp.inventario.application.InventarioService;
import com.example.conteoApp.producto.domain.Formato;
import com.example.conteoApp.stock.application.StockService;

import com.example.conteoApp.reporte.domain.ComparacionStockItem;
import com.example.conteoApp.conteo.domain.DetalleConteo;
import com.example.conteoApp.inventario.domain.Inventario;
import com.example.conteoApp.inventario.domain.ProductoSnapshot;
import com.example.conteoApp.conteo.domain.RegistroConteo;
import com.example.conteoApp.stock.domain.StockItem;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

@Service
public class ComparacionInventarioService {
    private final InventarioService inventarioService;
    private final StockService stockService;

    public ComparacionInventarioService(InventarioService inventarioService, StockService stockService) {
        this.inventarioService = inventarioService;
        this.stockService = stockService;
    }

    public List<ComparacionStockItem> comparar(Long inventarioId) {
        Inventario inventario = inventarioService.obtenerInventario(inventarioId);
        Map<Clave, Acumulado> acumulados = new LinkedHashMap<>();

        for (StockItem item : stockService.listar()) {
            if (item == null || item.getCodigoProducto() == null) continue;
            Clave clave = clave(item.getCodigoProducto(), item.getLote());
            Acumulado valor = acumulados.computeIfAbsent(clave,
                    ignored -> new Acumulado(item.getCodigoProducto(), item.getNombreProducto(), item.getFormato(), item.getLote()));
            valor.stock = valor.stock.add(cantidad(item.getCantidad()));
            valor.nombre = primero(valor.nombre, item.getNombreProducto());
            if (valor.formato == null) valor.formato = item.getFormato();
        }

        for (ProductoSnapshot snapshot : inventario.getStockInicial()) {
            if (snapshot == null || snapshot.getCodigo() == null) continue;
            Clave clave = clave(snapshot.getCodigo(), snapshot.getLote());
            Acumulado valor = acumulados.computeIfAbsent(clave,
                    ignored -> new Acumulado(snapshot.getCodigo(), snapshot.getNombre(), snapshot.getFormato(), snapshot.getLote()));
            valor.nombre = primero(valor.nombre, snapshot.getNombre());
            if (valor.formato == null) valor.formato = snapshot.getFormato();
        }

        for (RegistroConteo registro : inventario.getRegistros()) {
            if (registro == null || registro.getDetalles() == null) continue;
            for (DetalleConteo detalle : registro.getDetalles()) {
                if (detalle == null || detalle.getCodigoProducto() == null) continue;
                Clave clave = clave(detalle.getCodigoProducto(), detalle.getLote());
                Acumulado valor = acumulados.computeIfAbsent(clave,
                        ignored -> new Acumulado(detalle.getCodigoProducto(), detalle.getNombreProducto(), detalle.getFormato(), detalle.getLote()));
                valor.inventariado = valor.inventariado.add(cantidad(detalle.getCantidadFisica()));
                valor.contado = true;
                valor.nombre = primero(valor.nombre, detalle.getNombreProducto());
                if (valor.formato == null) valor.formato = detalle.getFormato();
            }
        }

        List<ComparacionStockItem> resultado = new ArrayList<>();
        acumulados.values().forEach(item -> resultado.add(new ComparacionStockItem(
                item.codigo, item.nombre, item.formato, item.lote, item.stock, item.inventariado, item.contado)));
        resultado.sort(Comparator.comparing(ComparacionStockItem::getCodigo, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(ComparacionStockItem::getLote, Comparator.nullsFirst(String.CASE_INSENSITIVE_ORDER)));
        return resultado;
    }

    private static Clave clave(String codigo, String lote) {
        return new Clave(normalizar(codigo), normalizar(lote));
    }

    private static String normalizar(String value) {
        return value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
    }

    private static String primero(String actual, String alternativa) {
        return actual == null || actual.isBlank() ? alternativa : actual;
    }

    private static BigDecimal cantidad(BigDecimal value) {
        return Objects.requireNonNullElse(value, BigDecimal.ZERO);
    }

    private record Clave(String codigo, String lote) { }

    private static final class Acumulado {
        private final String codigo;
        private String nombre;
        private com.example.conteoApp.producto.domain.Formato formato;
        private final String lote;
        private BigDecimal stock = BigDecimal.ZERO;
        private BigDecimal inventariado = BigDecimal.ZERO;
        private boolean contado;

        private Acumulado(String codigo, String nombre,
                          com.example.conteoApp.producto.domain.Formato formato, String lote) {
            this.codigo = codigo;
            this.nombre = nombre;
            this.formato = formato;
            this.lote = lote;
        }
    }
}
