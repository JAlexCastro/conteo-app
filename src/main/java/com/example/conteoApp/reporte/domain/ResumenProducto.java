
package com.example.conteoApp.reporte.domain;
import com.example.conteoApp.producto.domain.Formato;

import java.math.BigDecimal;
import java.time.LocalDate;

public class ResumenProducto {

    private String codigo;
    private String nombre;
    private Formato formato;
    private String lote;
    private BigDecimal cantidadFisica;
    private LocalDate fechaVencimiento;
    private String observaciones;

    public ResumenProducto() {
        this.cantidadFisica = BigDecimal.ZERO;
    }

    public ResumenProducto(
            String codigo,
            String nombre,
            Formato formato,
            String lote,
            BigDecimal cantidadFisica,
            LocalDate fechaVencimiento,
            String observaciones) {

        this.codigo = codigo;
        this.nombre = nombre;
        this.formato = formato;
        this.lote = lote;
        this.cantidadFisica = cantidadFisica != null
                ? cantidadFisica : BigDecimal.ZERO;
        this.fechaVencimiento = fechaVencimiento;
        this.observaciones = observaciones;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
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
        this.cantidadFisica = cantidadFisica != null
                ? cantidadFisica : BigDecimal.ZERO;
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

    // Acumula cantidades del mismo producto y lote.
    public void sumarCantidad(BigDecimal cantidad) {
        if (cantidad != null) {
            this.cantidadFisica = this.cantidadFisica.add(cantidad);
        }
    }
}
