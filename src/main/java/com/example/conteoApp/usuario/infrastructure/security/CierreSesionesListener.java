package com.example.conteoApp.usuario.infrastructure.security;

import com.example.conteoApp.usuario.domain.event.AccesoUsuarioModificadoEvent;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Cierra las sesiones abiertas de una cuenta cuando cambia su acceso. */
@Component
public class CierreSesionesListener {
    private final SessionRegistry sesiones;

    public CierreSesionesListener(SessionRegistry sesiones) { this.sesiones = sesiones; }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void cerrar(AccesoUsuarioModificadoEvent event) {
        for (Object principal : sesiones.getAllPrincipals()) {
            if (principal instanceof UserDetails usuario
                    && usuario.getUsername().equalsIgnoreCase(event.username())) {
                sesiones.getAllSessions(principal, false).forEach(SessionInformation::expireNow);
            }
        }
    }
}
