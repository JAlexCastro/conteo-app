package com.example.conteoApp.bodega.presentation.dto;

import com.example.conteoApp.bodega.domain.Ubicacion;

public class UbicacionForm {
    private Long id;
    private String fila;
    private String posicion;
    public Ubicacion toDomain() { return new Ubicacion(id, fila, posicion); }
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getFila() { return fila; }
    public void setFila(String fila) { this.fila = fila; }
    public String getPosicion() { return posicion; }
    public void setPosicion(String posicion) { this.posicion = posicion; }
}
