package com.helpdeskai.ia;

import com.helpdeskai.categorias.Categoria;
import com.helpdeskai.categorias.CategoriaRepository;
import com.helpdeskai.comentarios.ChatService;
import com.helpdeskai.common.ResourceNotFoundException;
import com.helpdeskai.ia.dto.AnalisisIaResultado;
import com.helpdeskai.sla.SlaService;
import com.helpdeskai.tickets.PrioridadTicket;
import com.helpdeskai.tickets.Ticket;
import com.helpdeskai.tickets.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class IaAnalysisService {

    private static final Logger log = LoggerFactory.getLogger(IaAnalysisService.class);

    private final GeminiClient geminiClient;
    private final TicketRepository ticketRepository;
    private final CategoriaRepository categoriaRepository;
    private final AnalisisIARepository analisisIARepository;
    private final ChatService chatService;
    private final SlaService slaService;

    @Transactional
    public AnalisisIA analizar(Long ticketId) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket no encontrado"));

        List<String> categorias = categoriaRepository.findAll().stream()
                .map(Categoria::getNombre)
                .toList();

        boolean esPrimerAnalisis = analisisIARepository.findByTicketId(ticketId).isEmpty();

        AnalisisIaResultado resultado = geminiClient.analizarTicket(
                ticket.getTitulo(), ticket.getDescripcion(), categorias
        );

        AnalisisIA analisis = analisisIARepository.findByTicketId(ticketId)
                .orElse(AnalisisIA.builder().ticket(ticket).build());

        analisis.setCategoriaSugerida(resultado.categoria());
        analisis.setPrioridadSugerida(resultado.prioridad());
        analisis.setResumen(resultado.resumen());
        analisis.setConfianza(resultado.confianza());
        analisis.setFeedbackTecnico(FeedbackTecnico.PENDIENTE);
        analisisIARepository.save(analisis);

        // Si el solicitante no eligió categoría, se usa la sugerida por la IA.
        if (ticket.getCategoria() == null) {
            categoriaRepository.findAll().stream()
                    .filter(c -> c.getNombre().equalsIgnoreCase(resultado.categoria()))
                    .findFirst()
                    .ifPresent(ticket::setCategoria);
        }

        // La prioridad del ticket nunca la define el solicitante: siempre la fija la IA.
        try {
            ticket.setPrioridad(PrioridadTicket.valueOf(resultado.prioridad()));
        } catch (IllegalArgumentException e) {
            log.warn("Prioridad sugerida por la IA no reconocida: {}", resultado.prioridad());
        }

        Long categoriaId = ticket.getCategoria() != null ? ticket.getCategoria().getId() : null;
        ticket.setSlaVencimiento(slaService.calcularVencimiento(ticket.getFechaCreacion(), categoriaId, ticket.getPrioridad()));

        ticketRepository.save(ticket);

        // Primer mensaje del chat: solo la primera vez y solo si nadie lo tomó todavía.
        if (esPrimerAnalisis && ticket.getAsignadoA() == null) {
            String saludo = ("¡Hola! Ya revisé tu ticket: %s. Un técnico lo va a atender pronto, "
                    + "pero mientras tanto puedo ayudarte si quieres contarme más detalles o "
                    + "intentar algún paso básico de solución.").formatted(resultado.resumen());
            chatService.agregarComentarioIa(ticket.getId(), saludo);
        }

        return analisis;
    }
}
