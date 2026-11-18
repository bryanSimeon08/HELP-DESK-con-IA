package com.helpdeskai.tickets;

import com.helpdeskai.categorias.Categoria;
import com.helpdeskai.categorias.CategoriaRepository;
import com.helpdeskai.comentarios.ChatService;
import com.helpdeskai.common.BusinessException;
import com.helpdeskai.common.ResourceNotFoundException;
import com.helpdeskai.historial.HistorialEstado;
import com.helpdeskai.historial.HistorialEstadoRepository;
import com.helpdeskai.ia.TicketCreadoEvent;
import com.helpdeskai.solicitantes.Solicitante;
import com.helpdeskai.solicitantes.SolicitanteRepository;
import com.helpdeskai.tickets.dto.CrearTicketRequest;
import com.helpdeskai.usuarios.Usuario;
import com.helpdeskai.usuarios.UsuarioRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TicketService {

    private final TicketRepository ticketRepository;
    private final SolicitanteRepository solicitanteRepository;
    private final CategoriaRepository categoriaRepository;
    private final UsuarioRepository usuarioRepository;
    private final HistorialEstadoRepository historialEstadoRepository;
    private final EntityManager entityManager;
    private final ApplicationEventPublisher eventPublisher;
    private final ChatService chatService;

    @Transactional
    public Ticket crearTicketComoInvitado(CrearTicketRequest request) {
        Solicitante solicitante = Solicitante.builder()
                .nombre(request.getNombreSolicitante())
                .email(request.getEmailSolicitante())
                .telefono(request.getTelefonoSolicitante())
                .build();
        solicitante = solicitanteRepository.save(solicitante);

        Categoria categoria = null;
        if (request.getCategoriaId() != null) {
            categoria = categoriaRepository.findById(request.getCategoriaId())
                    .orElseThrow(() -> new ResourceNotFoundException("Categoría no encontrada"));
        }

        Ticket ticket = Ticket.builder()
                .titulo(request.getTitulo())
                .descripcion(request.getDescripcion())
                .categoria(categoria)
                .creadoPorSolicitante(solicitante)
                .build();

        ticket = ticketRepository.save(ticket);
        entityManager.flush();
        // codigo_seguimiento y fecha_creacion los genera la BD (default), no Hibernate;
        // hay que refrescar la entidad para traerlos tras el insert.
        entityManager.refresh(ticket);

        registrarHistorial(ticket, null, EstadoTicket.NUEVO.name(), null);

        // El listener escucha esto DESPUÉS del commit y dispara el análisis de IA.
        eventPublisher.publishEvent(new TicketCreadoEvent(ticket.getId()));

        return ticket;
    }

    // Las lecturas usan consultas JPQL con JOIN FETCH: categoría y técnico llegan
    // en la misma consulta (open-in-view está desactivado, así que no se pueden
    // cargar de forma lazy después de cerrar la transacción).

    @Transactional(readOnly = true)
    public Ticket buscarPorCodigoSeguimiento(UUID codigo) {
        return ticketRepository.buscarPorCodigoConRelaciones(codigo)
                .orElseThrow(() -> new ResourceNotFoundException("Código de seguimiento no válido"));
    }

    @Transactional(readOnly = true)
    public List<Ticket> listarTodos() {
        return ticketRepository.listarConRelaciones();
    }

    @Transactional(readOnly = true)
    public Ticket buscarPorId(Long id) {
        return ticketRepository.buscarPorIdConRelaciones(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket no encontrado"));
    }

    @Transactional(readOnly = true)
    public List<Ticket> buscar(EstadoTicket estado, PrioridadTicket prioridad, String texto) {
        String patron = "%" + (texto == null ? "" : texto.trim().toLowerCase()) + "%";
        return ticketRepository.buscar(estado, prioridad, patron);
    }

    /**
     * Cierra en bloque los tickets RESUELTOS que no tuvieron actividad en los últimos
     * {@code dias} días. Todo ocurre en UNA transacción: el UPDATE masivo y el registro
     * en el historial se confirman juntos, o se revierten juntos si algo falla.
     *
     * @return cantidad de tickets cerrados
     */
    @Transactional
    public int cerrarResueltosInactivos(int dias, Usuario quienCierra) {
        if (dias < 1) {
            throw new BusinessException("La cantidad de días debe ser al menos 1");
        }

        OffsetDateTime ahora = OffsetDateTime.now();
        List<Ticket> aCerrar = ticketRepository.buscarResueltosAntesDe(EstadoTicket.RESUELTO, ahora.minusDays(dias));
        if (aCerrar.isEmpty()) {
            return 0;
        }

        aCerrar.forEach(t -> registrarHistorial(t, EstadoTicket.RESUELTO.name(), EstadoTicket.CERRADO.name(), quienCierra));

        List<Long> ids = aCerrar.stream().map(Ticket::getId).toList();
        return ticketRepository.cerrarTickets(ids, EstadoTicket.CERRADO, ahora);
    }

    @Transactional
    public Ticket asignarTecnico(Long ticketId, Long tecnicoId, Usuario quienAsigna) {
        Ticket ticket = buscarPorId(ticketId);
        Usuario tecnico = usuarioRepository.findById(tecnicoId)
                .orElseThrow(() -> new ResourceNotFoundException("Técnico no encontrado"));

        ticket.setAsignadoA(tecnico);
        return ticketRepository.save(ticket);
    }

    @Transactional
    public Ticket cambiarEstado(Long ticketId, EstadoTicket nuevoEstado, String comentarioSolucion, Usuario quienCambia) {
        Ticket ticket = buscarPorId(ticketId);

        boolean requiereSolucion = nuevoEstado == EstadoTicket.RESUELTO || nuevoEstado == EstadoTicket.CERRADO;
        if (requiereSolucion && (comentarioSolucion == null || comentarioSolucion.isBlank())) {
            throw new BusinessException("Debe documentar la solución antes de resolver o cerrar el ticket");
        }

        String estadoAnterior = ticket.getEstado().name();
        ticket.setEstado(nuevoEstado);
        ticket = ticketRepository.save(ticket);

        registrarHistorial(ticket, estadoAnterior, nuevoEstado.name(), quienCambia);

        // La solución queda guardada en el chat del ticket (misma transacción): si algo falla,
        // no se cambia el estado sin dejar la solución registrada, ni al revés.
        if (requiereSolucion) {
            chatService.registrarSolucion(ticket, comentarioSolucion, quienCambia);
        }

        eventPublisher.publishEvent(new TicketEstadoCambiadoEvent(ticket.getId(), nuevoEstado.name(), comentarioSolucion));

        return ticket;
    }

    @Transactional
    public Ticket calificarSatisfaccion(UUID codigo, int calificacion, String comentario) {
        Ticket ticket = buscarPorCodigoSeguimiento(codigo);

        boolean estaCerrado = ticket.getEstado() == EstadoTicket.RESUELTO || ticket.getEstado() == EstadoTicket.CERRADO;
        if (!estaCerrado) {
            throw new BusinessException("Solo se puede calificar un ticket resuelto o cerrado");
        }

        ticket.setCalificacionSatisfaccion(calificacion);
        ticket.setComentarioSatisfaccion(comentario);
        return ticketRepository.save(ticket);
    }

    private void registrarHistorial(Ticket ticket, String estadoAnterior, String estadoNuevo, Usuario usuario) {
        HistorialEstado historial = HistorialEstado.builder()
                .ticket(ticket)
                .estadoAnterior(estadoAnterior)
                .estadoNuevo(estadoNuevo)
                .usuario(usuario)
                .build();
        historialEstadoRepository.save(historial);
    }
}
