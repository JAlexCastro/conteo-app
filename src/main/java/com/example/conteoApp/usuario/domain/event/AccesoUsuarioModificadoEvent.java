package com.example.conteoApp.usuario.domain.event;

/** La cuenta se desactivó o cambió su nombre, rol o contraseña: sus sesiones abiertas ya no son válidas. */
public record AccesoUsuarioModificadoEvent(String username) { }
