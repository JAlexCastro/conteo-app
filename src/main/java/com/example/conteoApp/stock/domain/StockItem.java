
package com.example.conteoApp.stock.domain;
import com.example.conteoApp.producto.domain.Formato;

import java.math.BigDecimal;

public class StockItem {

    private Long id;
    private Long productoId;
    private String codigoProducto;
    private String nombreProducto;
    private Formato formato;
    private BigDecimal cantidad;

    // Datos de ubicación, inicialmente opcionales.
    private String bodega;
    private String lote;
    private String ubicacion;

    public StockItem() {
    }

    public StockItem(
            Long id,
            String codigoProducto,
            String nombreProducto,
            Formato formato,
            BigDecimal cantidad,
            String bodega,
            String lote,
            String ubicacion) {

        this.id = id;
        this.codigoProducto = codigoProducto;
        this.nombreProducto = nombreProducto;
        this.formato = formato;
        this.cantidad = cantidad;
        this.bodega = bodega;
        this.lote = lote;
        this.ubicacion = ubicacion;
    }

    public Long getId() {
        return id;
    }
    public Long getProductoId() { return productoId; }
    public void setProductoId(Long productoId) { this.productoId = productoId; }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCodigoProducto() {
        return codigoProducto;
    }

    public void setCodigoProducto(String codigoProducto) {
        this.codigoProducto = codigoProducto;
    }

    public String getNombreProducto() {
        return nombreProducto;
    }

    public void setNombreProducto(String nombreProducto) {
        this.nombreProducto = nombreProducto;
    }

    public Formato getFormato() {
        return formato;
    }

    public void setFormato(Formato formato) {
        this.formato = formato;
    }

    public BigDecimal getCantidad() {
        return cantidad;
    }

    public void setCantidad(BigDecimal cantidad) {
        this.cantidad = cantidad;
    }

    public String getBodega() {
        return bodega;
    }

    public void setBodega(String bodega) {
        this.bodega = bodega;
    }

    public String getLote() {
        return lote;
    }

    public void setLote(String lote) {
        this.lote = lote;
    }

    public String getUbicacion() {
        return ubicacion;
    }

    public void setUbicacion(String ubicacion) {
        this.ubicacion = ubicacion;
    }
}
