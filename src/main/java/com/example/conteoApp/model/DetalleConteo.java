package com.example.conteoApp.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class DetalleConteo {

    // Identificador de la fila original del Stock Actual
    private Long stockItemId;

    private String codigoProducto;
    private String nombreProducto;
    private Formato formato;

    private String lote;
    private BigDecimal cantidadFisica;

    private LocalDate fechaVencimiento;
    private String observaciones;

    public DetalleConteo() {
    }

    public DetalleConteo(
            String codigoProducto,
            String nombreProducto,
            Formato formato,
            String lote,
            BigDecimal cantidadFisica,
            LocalDate fechaVencimiento,
            String observaciones) {

        this.codigoProducto = codigoProducto;
        this.nombreProducto = nombreProducto;
        this.formato = formato;
        this.lote = lote;
        this.cantidadFisica = cantidadFisica;
        this.fechaVencimiento = fechaVencimiento;
        this.observaciones = observaciones;
    }

    public Long getStockItemId() {
        return stockItemId;
    }

    public void setStockItemId(Long stockItemId) {
        this.stockItemId = stockItemId;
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

    public String getLote() {
        return lote;
    }

    public void setLote(String lote) {
        this.lote = lote;
    }

    public BigDecimal getCantidadFisica() {
        return cantidadFisica;
    }

    public void setCantidadFisica(BigDecimal cantidadFisica) {
        this.cantidadFisica = cantidadFisica;
    }

    public LocalDate getFechaVencimiento() {
        return fechaVencimiento;
    }

    public void setFechaVencimiento(LocalDate fechaVencimiento) {
        this.fechaVencimiento = fechaVencimiento;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }
}