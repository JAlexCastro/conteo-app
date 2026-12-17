package com.example.conteoApp.model;

import java.math.BigDecimal;

public class Producto {

    private String codigo;
    private String nombre;
    private Formato formato;
    private BigDecimal cantidad;

    public Producto() {
    }

    public Producto(String codigo, String nombre,
                    Formato formato, BigDecimal cantidad) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.formato = formato;
        this.cantidad = cantidad;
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

    public BigDecimal getCantidad() {
        return cantidad;
    }

    public void setCantidad(BigDecimal cantidad) {
        this.cantidad = cantidad;
    }
}