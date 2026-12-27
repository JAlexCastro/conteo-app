package com.example.conteoApp.conteo.infrastructure.persistence;

import com.example.conteoApp.conteo.domain.ConteoAuditoria;
import com.example.conteoApp.conteo.domain.ConteoAuditoriaPort;
import org.springframework.stereotype.Repository;

@Repository
public class JpaConteoAuditoriaAdapter implements ConteoAuditoriaPort {
    private final ConteoAuditoriaJpaRepository repository;

    public JpaConteoAuditoriaAdapter(ConteoAuditoriaJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public void guardar(ConteoAuditoria auditoria) {
        repository.save(new ConteoAuditoriaEntity(auditoria.inventarioId(), auditoria.conteoId(),
                auditoria.snapshotId(), auditoria.userId(), auditoria.username(), auditoria.accion(),
                auditoria.valorAnterior(), auditoria.valorNuevo()));
    }
}
