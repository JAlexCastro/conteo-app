package com.example.conteoApp.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Inventario {

    private Long id;

    private String nombre;

    private LocalDateTime fechaCreacion;
    private LocalDateTime fechaInicio;
    private LocalDateTime fechaCierre;

    private EstadoInventario estado;

    private List<ProductoSnapshot> stockInicial = new ArrayList<>();

    private List<RegistroConteo> registros = new ArrayList<>();

    public Inventario() {
        this.estado = EstadoInventario.EN_EJECUCION;
        this.fechaCreacion = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public LocalDateTime getFechaInicio() {
        return fechaInicio;
    }

    public void setFechaInicio(LocalDateTime fechaInicio) {
        this.fechaInicio = fechaInicio;
    }

    public LocalDateTime getFechaCierre() {
        return fechaCierre;
    }

    public void setFechaCierre(LocalDateTime fechaCierre) {
        this.fechaCierre = fechaCierre;
    }

    public EstadoInventario getEstado() {
        return estado;
    }

    public void setEstado(EstadoInventario estado) {
        this.estado = estado;
    }

    public List<ProductoSnapshot> getStockInicial() {
        return stockInicial;
    }

    public void setStockInicial(List<ProductoSnapshot> stockInicial) {
        this.stockInicial = stockInicial;
    }

    public List<RegistroConteo> getRegistros() {
        return registros;
    }

    public void setRegistros(List<RegistroConteo> registros) {
        this.registros = registros;
    }
}
