package com.helpdeskai.ia;

import com.helpdeskai.categorias.Categoria;
import com.helpdeskai.categorias.CategoriaRepository;
import com.helpdeskai.comentarios.ChatService;
import com.helpdeskai.common.ResourceNotFoundException;
import com.helpdeskai.config.TransmisorEnVivo;
import com.helpdeskai.ia.dto.AnalisisIaResultado;
import com.helpdeskai.sla.SlaService;
import com.helpdeskai.tickets.PrioridadTicket;
import com.helpdeskai.tickets.Ticket;
import com.helpdeskai.tickets.TicketRepository;
import com.helpdeskai.tickets.dto.TicketResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Optional;

/**
 * Análisis de un ticket con la IA, en TRES pasos y sin @Transactional a propósito:
 *
 *   1. Lectura corta: título, descripción y categorías.
 *   2. Llamada a Gemini SIN ninguna transacción abierta: puede tardar varios segundos
 *      (más reintentos), y dentro de una transacción tendría una conexión de la base
 *      ocupada todo ese tiempo; con varios tickets a la vez el pool se agotaría y el
 *      resto del sistema quedaría esperando.
 *   3. Escritura corta: guarda el análisis y actualiza el ticket.
 */
@Service
public class IaAnalysisService {

    private static final Logger log = LoggerFactory.getLogger(IaAnalysisService.class);

    private final GeminiClient geminiClient;
    private final TicketRepository ticketRepository;
    private final CategoriaRepository categoriaRepository;
    private final AnalisisIARepository analisisIARepository;
    private final ChatService chatService;
    private final SlaService slaService;
    private final TransmisorEnVivo transmisor;
    private final TransactionTemplate lectura;
    private final TransactionTemplate escritura;

    public IaAnalysisService(GeminiClient geminiClient, TicketRepository ticketRepository,
                             CategoriaRepository categoriaRepository, AnalisisIARepository analisisIARepository,
                             ChatService chatService, SlaService slaService, TransmisorEnVivo transmisor,
                             PlatformTransactionManager transactionManager) {
        this.geminiClient = geminiClient;
        this.ticketRepository = ticketRepository;
        this.categoriaRepository = categoriaRepository;
        this.analisisIARepository = analisisIARepository;
        this.chatService = chatService;
        this.slaService = slaService;
        this.transmisor = transmisor;
        this.lectura = new TransactionTemplate(transactionManager);
        this.lectura.setReadOnly(true);
        this.escritura = new TransactionTemplate(transactionManager);
    }

    private record DatosParaIa(String titulo, String descripcion, List<String> categorias) {
    }

    public AnalisisIA analizar(Long ticketId) {
        // 1. Lo que necesita el prompt
        DatosParaIa datos = lectura.execute(estado -> {
            Ticket ticket = ticketRepository.findById(ticketId)
                    .orElseThrow(() -> new ResourceNotFoundException("Ticket no encontrado"));
            List<String> categorias = categoriaRepository.findAll().stream().map(Categoria::getNombre).toList();
            return new DatosParaIa(ticket.getTitulo(), ticket.getDescripcion(), categorias);
        });

        // 2. La IA, sin conexión a la base tomada
        AnalisisIaResultado resultado = geminiClient.analizarTicket(datos.titulo(), datos.descripcion(), datos.categorias());

        // 3. Guardar
        return escritura.execute(estado -> guardar(ticketId, resultado));
    }

    private AnalisisIA guardar(Long ticketId, AnalisisIaResultado resultado) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket no encontrado"));

        Optional<AnalisisIA> anterior = analisisIARepository.findByTicketId(ticketId);
        boolean esPrimerAnalisis = anterior.isEmpty();

        AnalisisIA analisis = anterior.orElse(AnalisisIA.builder().ticket(ticket).build());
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
        if (resultado.prioridad() != null) {
            try {
                ticket.setPrioridad(PrioridadTicket.valueOf(resultado.prioridad()));
            } catch (IllegalArgumentException e) {
                log.warn("Prioridad sugerida por la IA no reconocida: {}", resultado.prioridad());
            }
        }

        Long categoriaId = ticket.getCategoria() != null ? ticket.getCategoria().getId() : null;
        ticket.setSlaVencimiento(slaService.calcularVencimiento(ticket.getFechaCreacion(), categoriaId, ticket.getPrioridad()));

        ticketRepository.save(ticket);
        // Quien mira el ticket ve aparecer la categoría, la prioridad y el SLA sin recargar.
        transmisor.ticket(ticket.getCodigoSeguimiento(), TicketResponse.desde(ticket));

        // Primer mensaje del chat: solo la primera vez y solo si nadie lo tomó todavía.
        if (esPrimerAnalisis && ticket.getAsignadoA() == null) {
            // El resumen de Gemini a veces ya termina en punto: se quita para no mostrar "..".
            String resumen = resultado.resumen() == null ? "" : resultado.resumen().strip().replaceAll("[.\\s]+$", "");
            String saludo = ("¡Hola! Ya revisé tu ticket: %s. Un técnico lo va a atender pronto, "
                    + "pero mientras tanto puedo ayudarte si quieres contarme más detalles o "
                    + "intentar algún paso básico de solución.").formatted(resumen);
            chatService.agregarComentarioIa(ticket.getId(), saludo);
        }

        return analisis;
    }
}
