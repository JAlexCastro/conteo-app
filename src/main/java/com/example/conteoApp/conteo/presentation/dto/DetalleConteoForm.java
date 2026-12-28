package com.example.conteoApp.conteo.presentation.dto;

import com.example.conteoApp.conteo.domain.DetalleConteo;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public class DetalleConteoForm {
    @NotNull private Long stockItemId;
    private String lote;
    @NotNull @DecimalMin("0.0") private BigDecimal cantidadFisica;
    private LocalDate fechaVencimiento;
    private String observaciones;

    // Solo para mostrar en pantalla. No tienen setters: el navegador no puede enviarlos.
    private String codigoProducto;
    private String nombreProducto;

    public DetalleConteo toDomain() {
        DetalleConteo detalle = new DetalleConteo(null, null, null, lote, cantidadFisica, fechaVencimiento, observaciones);
        detalle.setStockItemId(stockItemId);
        return detalle;
    }
    static DetalleConteoForm from(DetalleConteo detalle) {
        DetalleConteoForm form = new DetalleConteoForm();
        form.stockItemId = detalle.getStockItemId();
        form.lote = detalle.getLote();
        form.cantidadFisica = detalle.getCantidadFisica();
        form.fechaVencimiento = detalle.getFechaVencimiento();
        form.observaciones = detalle.getObservaciones();
        return form;
    }
    public void mostrarProducto(String codigo, String nombre) {
        this.codigoProducto = codigo;
        this.nombreProducto = nombre;
    }
    public String getCodigoProducto() { return codigoProducto; }
    public String getNombreProducto() { return nombreProducto; }
    public Long getStockItemId() { return stockItemId; }
    public void setStockItemId(Long stockItemId) { this.stockItemId = stockItemId; }
    public String getLote() { return lote; }
    public void setLote(String lote) { this.lote = lote; }
    public BigDecimal getCantidadFisica() { return cantidadFisica; }
    public void setCantidadFisica(BigDecimal cantidadFisica) { this.cantidadFisica = cantidadFisica; }
    public LocalDate getFechaVencimiento() { return fechaVencimiento; }
    public void setFechaVencimiento(LocalDate fechaVencimiento) { this.fechaVencimiento = fechaVencimiento; }
    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }
}
