package com.example.conteoApp.conteo.infrastructure.websocket;

import com.example.conteoApp.inventario.domain.InventarioRepository;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.config.annotation.web.socket.EnableWebSocketSecurity;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
@EnableWebSocketSecurity
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {
    private final InventarioRepository inventarios;

    public WebSocketConfig(InventarioRepository inventarios) { this.inventarios = inventarios; }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic", "/queue");
        registry.setApplicationDestinationPrefixes("/app");
        registry.setUserDestinationPrefix("/user");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws");
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(new ChannelInterceptor() {
            @Override
            public Message<?> preSend(Message<?> message, MessageChannel channel) {
                StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
                if (accessor == null || accessor.getCommand() == null) return message;
                if (accessor.getCommand() == StompCommand.SEND) {
                    throw new AccessDeniedException("Los conteos se escriben mediante REST.");
                }
                if (accessor.getCommand() == StompCommand.SUBSCRIBE) {
                    String destination = accessor.getDestination();
                    if (destination == null || !destination.matches("/topic/inventarios/\\d+/conteos")) {
                        throw new AccessDeniedException("Destino de suscripción no permitido.");
                    }
                    long inventoryId = Long.parseLong(destination.split("/")[3]);
                    if (inventarios.findById(inventoryId).isEmpty()
                            || !(accessor.getUser() instanceof Authentication authentication)
                            || authentication.getAuthorities().stream().noneMatch(a ->
                            a.getAuthority().matches("ROLE_(MASTER|FISCALIZADOR|CONTADOR)"))) {
                        throw new AccessDeniedException("No tienes acceso a este inventario.");
                    }
                }
                return message;
            }
        });
    }
}
