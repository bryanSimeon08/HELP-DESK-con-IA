package com.helpdeskai.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * Canal de tiempo real para el chat de cada ticket. El front se conecta a
 * /ws (con SockJS como respaldo) y se suscribe a /topic/seguimiento/{código}
 * para recibir cada mensaje nuevo (del solicitante, del técnico o de la IA)
 * apenas se guarda, sin necesidad de recargar ni hacer polling.
 *
 * La conexión es pública (el solicitante no tiene cuenta), por eso
 * {@link FiltroCanalesWebSocket} limita a qué se puede suscribir cada cliente
 * y prohíbe que los clientes publiquen mensajes.
 */
@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final FiltroCanalesWebSocket filtroCanales;

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns("http://localhost:4200", "http://localhost:*")
                .withSockJS();
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic");
        registry.setApplicationDestinationPrefixes("/app");
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(filtroCanales);
    }
}
