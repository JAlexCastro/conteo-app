package com.example.conteoApp.conteo.infrastructure.websocket;
import com.example.conteoApp.conteo.domain.event.ConteoGuardadoEvent;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class ConteoWebSocketPublisher {
    private final SimpMessagingTemplate messaging;

    public ConteoWebSocketPublisher(SimpMessagingTemplate messaging) { this.messaging = messaging; }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publicar(ConteoGuardadoEvent event) {
        messaging.convertAndSend("/topic/inventarios/" + event.inventarioId() + "/conteos", event);
    }
}
