package com.example.conteoApp.reporte.domain;

import com.example.conteoApp.producto.domain.Formato;
import com.example.conteoApp.shared.util.FormatoNumeroChile;

import java.math.BigDecimal;

/**
 * Una línea del stock inicial del inventario comparada con su conteo.
 * Usuario, bodega y ubicación son null mientras la línea no se haya contado.
 */
public class ComparacionStockItem {
    private final Long stockItemId;
    private final String codigo;
    private final String nombre;
    private final Formato formato;
    private final String lote;
    private final BigDecimal stockInicial;
    private final BigDecimal cantidadInventariada;
    private final boolean contado;
    private final String usuario;
    private final String bodega;
    private final String ubicacion;

    public ComparacionStockItem(Long stockItemId, String codigo, String nombre, Formato formato, String lote,
                                BigDecimal stockInicial, BigDecimal cantidadInventariada, boolean contado,
                                String usuario, String bodega, String ubicacion) {
        this.stockItemId = stockItemId;
        this.codigo = codigo;
        this.nombre = nombre;
        this.formato = formato;
        this.lote = lote;
        this.stockInicial = stockInicial;
        this.cantidadInventariada = cantidadInventariada;
        this.contado = contado;
        this.usuario = usuario;
        this.bodega = bodega;
        this.ubicacion = ubicacion;
    }

    public Long getStockItemId() { return stockItemId; }
    public String getCodigo() { return codigo; }
    public String getNombre() { return nombre; }
    public Formato getFormato() { return formato; }
    public String getLote() { return lote; }
    public String getLoteVisible() { return lote == null || lote.isBlank() ? "Sin lote" : lote; }
    public BigDecimal getStockInicial() { return stockInicial; }
    public BigDecimal getCantidadInventariada() { return cantidadInventariada; }
    public boolean isContado() { return contado; }
    public String getUsuario() { return usuario; }
    public String getBodega() { return bodega; }
    public String getUbicacion() { return ubicacion; }
    public BigDecimal getDiferencia() { return cantidadInventariada.subtract(stockInicial); }
    public String getStockInicialChile() { return FormatoNumeroChile.formatear(stockInicial); }
    public String getCantidadInventariadaChile() { return FormatoNumeroChile.formatear(cantidadInventariada); }
    public String getDiferenciaChile() { return FormatoNumeroChile.formatear(getDiferencia()); }

    public String getEstado() {
        if (!contado) return "Sin Contar";
        int comparacion = getDiferencia().compareTo(BigDecimal.ZERO);
        return comparacion == 0 ? "Coincide" : comparacion > 0 ? "Sobrante" : "Faltante";
    }
}
