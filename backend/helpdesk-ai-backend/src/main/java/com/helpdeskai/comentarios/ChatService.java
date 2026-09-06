package com.helpdeskai.comentarios;

import com.helpdeskai.comentarios.dto.ComentarioResponse;
import com.helpdeskai.common.ResourceNotFoundException;
import com.helpdeskai.ia.NuevoMensajeEvent;
import com.helpdeskai.tickets.Ticket;
import com.helpdeskai.tickets.TicketRepository;
import com.helpdeskai.usuarios.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Punto único para escribir y leer el chat de un ticket. Cada mensaje nuevo
 * se transmite en vivo por WebSocket a /topic/tickets/{id} — así el
 * solicitante (en /seguimiento) y el técnico (en /tickets/:id) lo ven sin
 * recargar la página.
 */
@Service
@RequiredArgsConstructor
public class ChatService {

    private final ComentarioRepository comentarioRepository;
    private final TicketRepository ticketRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public List<ComentarioResponse> listarPorTicket(Long ticketId) {
        return comentarioRepository.findByTicketIdOrderByFechaAsc(ticketId).stream()
                .map(ComentarioResponse::desde)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ComentarioResponse> listarPorCodigo(UUID codigo) {
        Ticket ticket = buscarPorCodigo(codigo);
        return listarPorTicket(ticket.getId());
    }

    @Transactional
    public ComentarioResponse agregarComentarioTecnico(Long ticketId, String mensaje, Usuario autor) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket no encontrado"));
        return guardarYTransmitir(ticket, AutorTipo.TECNICO, autor.getId(), mensaje);
    }

    @Transactional
    public ComentarioResponse agregarComentarioSolicitante(UUID codigo, String mensaje) {
        Ticket ticket = buscarPorCodigo(codigo);
        ComentarioResponse guardado = guardarYTransmitir(ticket, AutorTipo.SOLICITANTE, null, mensaje);

        // Solo si nadie ha tomado el ticket todavía dejamos que la IA responda.
        if (ticket.getAsignadoA() == null) {
            eventPublisher.publishEvent(new NuevoMensajeEvent(ticket.getId()));
        }
        return guardado;
    }

    @Transactional
    public ComentarioResponse agregarComentarioIa(Long ticketId, String mensaje) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket no encontrado"));
        return guardarYTransmitir(ticket, AutorTipo.IA, null, mensaje);
    }

    private ComentarioResponse guardarYTransmitir(Ticket ticket, AutorTipo tipo, Long autorId, String mensaje) {
        Comentario comentario = Comentario.builder()
                .ticket(ticket)
                .autorTipo(tipo)
                .autorId(autorId)
                .mensaje(mensaje)
                .build();
        comentario = comentarioRepository.save(comentario);

        ComentarioResponse response = ComentarioResponse.desde(comentario);
        messagingTemplate.convertAndSend("/topic/tickets/" + ticket.getId(), response);
        return response;
    }

    private Ticket buscarPorCodigo(UUID codigo) {
        return ticketRepository.findByCodigoSeguimiento(codigo)
                .orElseThrow(() -> new ResourceNotFoundException("Código de seguimiento no válido"));
    }
}
