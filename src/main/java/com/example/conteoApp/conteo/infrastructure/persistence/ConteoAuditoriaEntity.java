package com.example.conteoApp.conteo.infrastructure.persistence;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "conteo_auditoria")
public class ConteoAuditoriaEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "inventario_id", nullable = false)
    private Long inventarioId;
    @Column(name = "conteo_id", nullable = false)
    private Long conteoId;
    @Column(name = "snapshot_id")
    private Long snapshotId;
    @Column(name = "user_id")
    private Long userId;
    @Column(nullable = false, length = 100)
    private String username;
    @Column(nullable = false, length = 32)
    private String accion;
    @Column(name = "valor_anterior", columnDefinition = "text")
    private String valorAnterior;
    @Column(name = "valor_nuevo", columnDefinition = "text")
    private String valorNuevo;
    @Column(name = "ocurrido_en", nullable = false)
    private Instant ocurridoEn = Instant.now();

    protected ConteoAuditoriaEntity() { }
    public ConteoAuditoriaEntity(Long inventarioId, Long conteoId, Long snapshotId, Long userId,
                                 String username, String accion, String valorAnterior, String valorNuevo) {
        this.inventarioId = inventarioId; this.conteoId = conteoId; this.snapshotId = snapshotId;
        this.userId = userId; this.username = username; this.accion = accion;
        this.valorAnterior = valorAnterior; this.valorNuevo = valorNuevo;
    }
}
