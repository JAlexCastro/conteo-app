package com.example.conteoApp.conteo.domain.exception;

public class UbicacionYaContadaException extends RuntimeException {
    public UbicacionYaContadaException() {
        super("La posición seleccionada ya está contabilizada. ¿Deseas actualizar el conteo existente?");
    }
}
