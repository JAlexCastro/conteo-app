package com.example.conteoApp.conteo.domain;

public record ConteoAuditoria(Long inventarioId, Long conteoId, Long snapshotId, Long userId,
                              String username, String accion, String valorAnterior, String valorNuevo) { }
