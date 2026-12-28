package com.example.conteoApp.reporte.domain;

import com.example.conteoApp.producto.domain.Formato;
import com.example.conteoApp.shared.util.FormatoNumeroChile;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Un producto del inventario: la suma de sus líneas de stock inicial
 * comparada con la suma de lo contado en todas las ubicaciones.
 */
public class ComparacionStockItem {
    private final String codigo;
    private final String nombre;
    private final Formato formato;
    private final String lote;
    private final BigDecimal stockInicial;
    private final BigDecimal cantidadInventariada;
    private final List<ConteoProducto> conteos;

    public ComparacionStockItem(String codigo, String nombre, Formato formato, String lote,
                                BigDecimal stockInicial, List<ConteoProducto> conteos) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.formato = formato;
        this.lote = lote;
        this.stockInicial = stockInicial;
        this.conteos = List.copyOf(conteos);
        this.cantidadInventariada = conteos.stream().map(ConteoProducto::cantidad)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public String getCodigo() { return codigo; }
    public String getNombre() { return nombre; }
    public Formato getFormato() { return formato; }
    public String getLote() { return lote; }
    /** Lotes encontrados al contar; si aún no se cuenta, el del stock inicial. */
    public String getLoteVisible() {
        String contados = conteos.stream().map(ConteoProducto::lote)
                .filter(valor -> valor != null && !valor.isBlank())
                .distinct().sorted().collect(Collectors.joining(", "));
        if (!contados.isEmpty()) return contados;
        return lote == null || lote.isBlank() ? "Sin lote" : lote;
    }
    public BigDecimal getStockInicial() { return stockInicial; }
    public BigDecimal getCantidadInventariada() { return cantidadInventariada; }
    public List<ConteoProducto> getConteos() { return conteos; }
    public boolean isContado() { return !conteos.isEmpty(); }
    public BigDecimal getDiferencia() { return cantidadInventariada.subtract(stockInicial); }
    public String getStockInicialChile() { return FormatoNumeroChile.formatear(stockInicial); }
    public String getCantidadInventariadaChile() { return FormatoNumeroChile.formatear(cantidadInventariada); }
    public String getDiferenciaChile() { return FormatoNumeroChile.formatear(getDiferencia()); }

    public String getEstado() {
        if (!isContado()) return "Sin Contar";
        int comparacion = getDiferencia().compareTo(BigDecimal.ZERO);
        return comparacion == 0 ? "Coincide" : comparacion > 0 ? "Sobrante" : "Faltante";
    }
}
