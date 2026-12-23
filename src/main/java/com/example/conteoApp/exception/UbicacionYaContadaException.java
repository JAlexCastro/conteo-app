package com.example.conteoApp.exception;

public class UbicacionYaContadaException extends RuntimeException {
    public UbicacionYaContadaException() {
        super("La posición seleccionada ya está contabilizada. ¿Deseas actualizar el conteo existente?");
    }
}
