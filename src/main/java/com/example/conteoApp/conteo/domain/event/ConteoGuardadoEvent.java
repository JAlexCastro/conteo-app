package com.example.conteoApp.conteo.domain.event;

public record ConteoGuardadoEvent(Long inventarioId, Long conteoId, String accion) { }
