package com.helpdeskai.config;

import org.junit.jupiter.api.Test;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** Qué frames STOMP deja pasar el filtro del WebSocket (sin levantar Spring). */
class FiltroCanalesWebSocketTest {

    private final FiltroCanalesWebSocket filtro = new FiltroCanalesWebSocket();
    private final UUID codigo = UUID.randomUUID();

    private Message<byte[]> frame(StompCommand comando, String destino) {
        StompHeaderAccessor stomp = StompHeaderAccessor.create(comando);
        stomp.setSessionId("sesion-1");
        if (destino != null) {
            stomp.setDestination(destino);
        }
        if (comando == StompCommand.SUBSCRIBE) {
            stomp.setSubscriptionId("sub-1");
        }
        return MessageBuilder.createMessage(new byte[0], stomp.getMessageHeaders());
    }

    @Test
    void permiteSuscribirseAlChatAdjuntosYEstadoConElCodigoExacto() {
        assertNotNull(filtro.preSend(frame(StompCommand.SUBSCRIBE, CanalesTicket.comentarios(codigo)), null));
        assertNotNull(filtro.preSend(frame(StompCommand.SUBSCRIBE, CanalesTicket.adjuntos(codigo)), null));
        assertNotNull(filtro.preSend(frame(StompCommand.SUBSCRIBE, CanalesTicket.ticket(codigo)), null));
    }

    @Test
    void rechazaSubcanalesQueNoExisten() {
        assertThrows(MessagingException.class,
                () -> filtro.preSend(frame(StompCommand.SUBSCRIBE, CanalesTicket.comentarios(codigo) + "/otro"), null));
    }

    @Test
    void rechazaElCanalPorIdNumerico() {
        assertThrows(MessagingException.class, () -> filtro.preSend(frame(StompCommand.SUBSCRIBE, "/topic/tickets/1"), null));
    }

    @Test
    void rechazaComodinesQueEscucharianTodosLosTickets() {
        for (String destino : new String[]{"/topic/**", "/topic/seguimiento/*", "/topic/seguimiento/**",
                "/topic/seguimiento/" + codigo + "/**"}) {
            assertThrows(MessagingException.class, () -> filtro.preSend(frame(StompCommand.SUBSCRIBE, destino), null), destino);
        }
    }

    @Test
    void rechazaQueUnClientePubliqueMensajes() {
        // Antes, un SEND a /topic/... llegaba a todos los suscriptores como si fuera del servidor.
        assertThrows(MessagingException.class,
                () -> filtro.preSend(frame(StompCommand.SEND, CanalesTicket.comentarios(codigo)), null));
        assertThrows(MessagingException.class, () -> filtro.preSend(frame(StompCommand.SEND, "/app/cualquiera"), null));
    }

    @Test
    void dejaPasarConexionYDesuscripcion() {
        assertNotNull(filtro.preSend(frame(StompCommand.CONNECT, null), null));
        assertNotNull(filtro.preSend(frame(StompCommand.UNSUBSCRIBE, null), null));
        assertNotNull(filtro.preSend(frame(StompCommand.DISCONNECT, null), null));
    }
}
