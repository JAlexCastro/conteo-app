package com.example.conteoApp.reporte.domain;
import com.example.conteoApp.producto.domain.Formato;

import java.math.BigDecimal;
import com.example.conteoApp.shared.util.FormatoNumeroChile;

public class ComparacionStockItem {
    private final String codigo;
    private final String nombre;
    private final Formato formato;
    private final String lote;
    private final BigDecimal stockActual;
    private final BigDecimal cantidadInventariada;
    private final boolean contado;

    public ComparacionStockItem(String codigo, String nombre, Formato formato, String lote,
                                BigDecimal stockActual, BigDecimal cantidadInventariada,
                                boolean contado) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.formato = formato;
        this.lote = lote;
        this.stockActual = stockActual;
        this.cantidadInventariada = cantidadInventariada;
        this.contado = contado;
    }

    public String getCodigo() { return codigo; }
    public String getNombre() { return nombre; }
    public Formato getFormato() { return formato; }
    public String getLote() { return lote; }
    public String getLoteVisible() { return lote == null || lote.isBlank() ? "Sin lote" : lote; }
    public BigDecimal getStockActual() { return stockActual; }
    public BigDecimal getCantidadInventariada() { return cantidadInventariada; }
    public boolean isContado() { return contado; }
    public BigDecimal getDiferencia() { return cantidadInventariada.subtract(stockActual); }
    public String getStockActualChile() { return FormatoNumeroChile.formatear(stockActual); }
    public String getCantidadInventariadaChile() { return FormatoNumeroChile.formatear(cantidadInventariada); }
    public String getDiferenciaChile() { return FormatoNumeroChile.formatear(getDiferencia()); }
    public String getEstado() {
        if (!contado) return "Sin Contar";
        int comparacion = getDiferencia().compareTo(BigDecimal.ZERO);
        return comparacion == 0 ? "Coincide" : comparacion > 0 ? "Sobrante" : "Faltante";
    }
}
