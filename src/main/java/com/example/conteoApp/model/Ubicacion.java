
package com.example.conteoApp.model;

public class Ubicacion {

    private Long id;
    private String fila;
    private String posicion;

    public Ubicacion() {
    }

    public Ubicacion(Long id, String fila, String posicion) {
        this.id = id;
        this.fila = fila;
        this.posicion = posicion;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFila() {
        return fila;
    }

    public void setFila(String fila) {
        this.fila = fila;
    }

    public String getPosicion() {
        return posicion;
    }

    public void setPosicion(String posicion) {
        this.posicion = posicion;
    }
}
