package com.example.conteoApp.conteo.domain.exception;

public class UbicacionYaContadaException extends RuntimeException {
    private final Long registroId;

    public UbicacionYaContadaException(Long registroId) {
        super("Esta ubicación ya tiene un conteo registrado y no se puede sobrescribir.");
        this.registroId = registroId;
    }

    /** Conteo que ya ocupa la ubicación. */
    public Long getRegistroId() { return registroId; }
}
