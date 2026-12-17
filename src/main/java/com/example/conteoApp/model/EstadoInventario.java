package com.example.conteoApp.model;


public enum EstadoInventario {

    EN_EJECUCION("En ejecución"),
    CERRADO("Cerrado");

    private final String descripcion;

    EstadoInventario(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getDescripcion() {
        return descripcion;
    }
}
