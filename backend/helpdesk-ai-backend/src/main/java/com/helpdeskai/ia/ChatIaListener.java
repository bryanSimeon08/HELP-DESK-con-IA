package com.helpdeskai.ia;

import com.helpdeskai.comentarios.ChatService;
import com.helpdeskai.comentarios.Comentario;
import com.helpdeskai.comentarios.ComentarioRepository;
import com.helpdeskai.tickets.Ticket;
import com.helpdeskai.tickets.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;

/**
 * "Chat complementario": mientras el ticket NO tiene técnico asignado, la IA
 * responde cada mensaje del solicitante. En cuanto un técnico toma el ticket
 * (PUT /tickets/{id}/tomar o /asignar), este listener deja de intervenir —
 * el técnico revisa el historial y decide si la IA ya resolvió el caso o si
 * hace falta seguir.
 *
 * Sin @Transactional a propósito: las lecturas y la escritura final usan cada una su
 * propia transacción corta, y la llamada a Gemini (que puede tardar) va en medio sin
 * ocupar una conexión de la base.
 */
@Component
@RequiredArgsConstructor
public class ChatIaListener {

    private static final Logger log = LoggerFactory.getLogger(ChatIaListener.class);

    private final GeminiClient geminiClient;
    private final TicketRepository ticketRepository;
    private final ComentarioRepository comentarioRepository;
    private final ChatService chatService;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void alRecibirMensaje(NuevoMensajeEvent evento) {
        try {
            Ticket ticket = ticketRepository.findById(evento.ticketId()).orElseThrow();

            // Puede haber cambiado entre el commit y la ejecución async.
            if (ticket.getAsignadoA() != null) {
                return;
            }

            List<String> historial = comentarioRepository.findByTicketIdOrderByFechaAsc(ticket.getId()).stream()
                    .map(this::formatear)
                    .toList();

            String respuesta = geminiClient.responderChat(ticket.getTitulo(), ticket.getDescripcion(), historial);

            // Si un técnico tomó el ticket mientras la IA pensaba, la IA ya no responde.
            boolean sigueSinTecnico = ticketRepository.findById(ticket.getId())
                    .map(t -> t.getAsignadoA() == null)
                    .orElse(false);
            if (sigueSinTecnico) {
                chatService.agregarComentarioIa(ticket.getId(), respuesta);
            }
        } catch (Exception e) {
            log.warn("La IA no pudo responder en el chat del ticket {}", evento.ticketId(), e);
        }
    }

    private String formatear(Comentario c) {
        String quien = switch (c.getAutorTipo()) {
            case SOLICITANTE -> "Usuario";
            case TECNICO -> "Técnico";
            case IA -> "Asistente IA";
        };
        return quien + ": " + c.getMensaje();
    }
}
