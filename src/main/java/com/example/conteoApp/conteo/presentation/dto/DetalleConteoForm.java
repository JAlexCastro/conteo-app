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

    public DetalleConteo toDomain() {
        DetalleConteo detalle = new DetalleConteo(null, null, null, lote, cantidadFisica, fechaVencimiento, observaciones);
        detalle.setStockItemId(stockItemId);
        return detalle;
    }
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
