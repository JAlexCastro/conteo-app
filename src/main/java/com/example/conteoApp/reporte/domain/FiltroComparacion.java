package com.example.conteoApp.reporte.domain;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.StringJoiner;

/**
 * Filtros de la comparación. Aplica en el servidor las mismas reglas que
 * comparar-stock.js usa en pantalla, para que el Excel coincida con lo visible.
 */
public record FiltroComparacion(
        String codigo, String producto, String formato, String lote, String estado,
        String usuario, String bodega,
        BigDecimal minStock, BigDecimal maxStock,
        BigDecimal minContado, BigDecimal maxContado,
        BigDecimal minDiferencia, BigDecimal maxDiferencia) {

    public List<ComparacionStockItem> aplicar(List<ComparacionStockItem> items) {
        return items.stream().filter(this::coincide).toList();
    }

    /** Indica si se filtra por quién contó o en qué bodega. */
    public boolean filtraConteos() {
        return (usuario != null && !usuario.isBlank()) || (bodega != null && !bodega.isBlank());
    }

    /** Conteos del producto que cumplen a la vez el filtro de usuario y el de bodega. */
    public List<ConteoProducto> conteos(ComparacionStockItem item) {
        return item.getConteos().stream()
                .filter(conteo -> igual(conteo.usuario(), usuario) && igual(conteo.bodega(), bodega))
                .toList();
    }

    private boolean coincide(ComparacionStockItem item) {
        return contiene(item.getCodigo(), codigo)
                && contiene(item.getNombre(), producto)
                && contiene(item.getLoteVisible(), lote)
                && igual(item.getFormato() == null ? null : item.getFormato().name(), formato)
                && igual(item.getEstado(), estado)
                && (!filtraConteos() || !conteos(item).isEmpty())
                && enRango(item.getStockInicial(), minStock, maxStock)
                && enRango(item.getCantidadInventariada(), minContado, maxContado)
                && enRango(item.getDiferencia(), minDiferencia, maxDiferencia);
    }

    /** Texto que se muestra en el Excel; vacío si no hay filtros. */
    public String descripcion() {
        StringJoiner texto = new StringJoiner("; ");
        agregar(texto, "Usuario", usuario);
        agregar(texto, "Bodega", bodega);
        agregar(texto, "Código", codigo);
        agregar(texto, "Producto", producto);
        agregar(texto, "Formato", formato);
        agregar(texto, "Lote", lote);
        agregar(texto, "Estado", estado);
        agregar(texto, "Stock inicial mín.", minStock);
        agregar(texto, "Stock inicial máx.", maxStock);
        agregar(texto, "Inventariado mín.", minContado);
        agregar(texto, "Inventariado máx.", maxContado);
        agregar(texto, "Diferencia mín.", minDiferencia);
        agregar(texto, "Diferencia máx.", maxDiferencia);
        return texto.toString();
    }

    private static void agregar(StringJoiner texto, String nombre, Object valor) {
        if (valor != null && !valor.toString().isBlank()) texto.add(nombre + ": " + valor);
    }

    private static boolean contiene(String valor, String busqueda) {
        return busqueda == null || busqueda.isBlank()
                || (valor != null && valor.toLowerCase(Locale.ROOT)
                .contains(busqueda.trim().toLowerCase(Locale.ROOT)));
    }

    private static boolean igual(String valor, String seleccionado) {
        return seleccionado == null || seleccionado.isBlank() || seleccionado.equals(valor);
    }

    private static boolean enRango(BigDecimal valor, BigDecimal minimo, BigDecimal maximo) {
        return (minimo == null || valor.compareTo(minimo) >= 0)
                && (maximo == null || valor.compareTo(maximo) <= 0);
    }
}
