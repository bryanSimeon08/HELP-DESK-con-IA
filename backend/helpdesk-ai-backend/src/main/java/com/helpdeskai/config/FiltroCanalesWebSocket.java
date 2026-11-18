package com.helpdeskai.config;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.stereotype.Component;

/**
 * Revisa cada frame STOMP que llega DESDE el navegador antes de que lo procese el broker.
 *
 *  - SEND: siempre se rechaza. Los mensajes del chat se envían por la API REST (que valida el
 *    código o el JWT y los guarda en la BD); el WebSocket es solo de bajada. Sin este bloqueo,
 *    el broker simple reenviaría a todos los suscriptores cualquier frame SEND a "/topic/...",
 *    y un extraño podría hacer aparecer mensajes falsos de "Técnico de soporte" en un chat.
 *  - SUBSCRIBE: solo a "/topic/seguimiento/{código}" (ver {@link CanalesTicket}).
 *
 * Al lanzar la excepción, Spring responde al cliente con un frame ERROR y cierra la sesión.
 */
@Component
public class FiltroCanalesWebSocket implements ChannelInterceptor {

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor stomp = StompHeaderAccessor.wrap(message);
        StompCommand comando = stomp.getCommand();

        if (comando == StompCommand.SEND) {
            throw new MessagingException(message, "No se permite publicar mensajes por WebSocket.");
        }
        if (comando == StompCommand.SUBSCRIBE) {
            String destino = stomp.getDestination();
            if (destino == null || !CanalesTicket.SUSCRIPCION_PERMITIDA.matcher(destino).matches()) {
                throw new MessagingException(message, "Suscripción no permitida.");
            }
        }
        return message;
    }
}
