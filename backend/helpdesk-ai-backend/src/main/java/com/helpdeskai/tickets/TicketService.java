package com.helpdeskai.tickets;

import com.helpdeskai.categorias.Categoria;
import com.helpdeskai.categorias.CategoriaRepository;
import com.helpdeskai.comentarios.ChatService;
import com.helpdeskai.common.BusinessException;
import com.helpdeskai.common.ResourceNotFoundException;
import com.helpdeskai.config.TransmisorEnVivo;
import com.helpdeskai.historial.HistorialAsignacion;
import com.helpdeskai.historial.HistorialAsignacionRepository;
import com.helpdeskai.historial.HistorialEstado;
import com.helpdeskai.historial.HistorialEstadoRepository;
import com.helpdeskai.ia.TicketCreadoEvent;
import com.helpdeskai.privacidad.PoliticaPrivacidad;
import com.helpdeskai.solicitantes.Solicitante;
import com.helpdeskai.solicitantes.SolicitanteRepository;
import com.helpdeskai.tickets.dto.CrearTicketRequest;
import com.helpdeskai.tickets.dto.TicketResponse;
import com.helpdeskai.usuarios.RolUsuario;
import com.helpdeskai.usuarios.Usuario;
import com.helpdeskai.usuarios.UsuarioRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
    private final HistorialAsignacionRepository historialAsignacionRepository;
    private final TransmisorEnVivo transmisor;
    private final PoliticaPrivacidad politicaPrivacidad;

    @Transactional
    public Ticket crearTicketComoInvitado(CrearTicketRequest request) {
        Solicitante solicitante = Solicitante.builder()
                .nombre(request.getNombreSolicitante())
                .email(request.getEmailSolicitante())
                .telefono(request.getTelefonoSolicitante())
                // @AssertTrue ya exigió el consentimiento: se guarda cuándo y qué versión aceptó.
                .fechaConsentimiento(OffsetDateTime.now())
                .versionPolitica(politicaPrivacidad.version())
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

    /** El administrador reparte el trabajo: solo a técnicos activos y nunca en un ticket cerrado. */
    @Transactional
    public Ticket asignarTecnico(Long ticketId, Long tecnicoId, Usuario quienAsigna) {
        Ticket ticket = buscarPorId(ticketId);
        if (ticket.getEstado() == EstadoTicket.CERRADO) {
            throw new BusinessException("El ticket está cerrado: ya no se puede reasignar.");
        }
        Usuario tecnico = usuarioRepository.findById(tecnicoId)
                .orElseThrow(() -> new ResourceNotFoundException("Técnico no encontrado"));
        if (tecnico.getRol() != RolUsuario.TECNICO) {
            throw new BusinessException("Solo se pueden asignar tickets a técnicos.");
        }
        if (!tecnico.isActivo()) {
            throw new BusinessException(tecnico.getNombre() + " está desactivado: no se le pueden asignar tickets.");
        }
        if (esElMismo(ticket.getAsignadoA(), tecnico)) {
            return ticket;
        }

        asignar(ticket, tecnico, quienAsigna);
        return guardarYTransmitir(ticket);
    }

    /**
     * El propio técnico toma un ticket libre. No puede quitárselo a otro técnico: para eso
     * está la reasignación del administrador.
     */
    @Transactional
    public Ticket tomar(Long ticketId, Usuario tecnico) {
        Ticket ticket = buscarPorId(ticketId);
        if (ticket.getEstado() == EstadoTicket.CERRADO) {
            throw new BusinessException("El ticket está cerrado: ya no se puede tomar.");
        }
        Usuario actual = ticket.getAsignadoA();
        if (esElMismo(actual, tecnico)) {
            return ticket;
        }
        if (actual != null) {
            throw new BusinessException("Este ticket ya lo tomó " + actual.getNombre()
                    + ". Si hay que cambiarlo, un administrador puede reasignarlo.");
        }

        asignar(ticket, tecnico, tecnico);
        return guardarYTransmitir(ticket);
    }

    @Transactional
    public Ticket cambiarEstado(Long ticketId, EstadoTicket nuevoEstado, String comentarioSolucion, Usuario quienCambia) {
        Ticket ticket = buscarPorId(ticketId);
        EstadoTicket actual = ticket.getEstado();

        if (actual == nuevoEstado) {
            throw new BusinessException("El ticket ya está " + nombre(actual) + ".");
        }
        if (!TRANSICIONES.get(actual).contains(nuevoEstado)) {
            throw new BusinessException(actual == EstadoTicket.CERRADO
                    ? "El ticket está cerrado: ya no se puede cambiar su estado."
                    : "No se puede pasar un ticket " + nombre(actual) + " a " + nombre(nuevoEstado) + ".");
        }

        boolean requiereSolucion = nuevoEstado == EstadoTicket.RESUELTO || nuevoEstado == EstadoTicket.CERRADO;
        if (requiereSolucion && (comentarioSolucion == null || comentarioSolucion.isBlank())) {
            throw new BusinessException("Debe documentar la solución antes de resolver o cerrar el ticket");
        }

        exigirResponsable(ticket, quienCambia);

        ticket.setEstado(nuevoEstado);
        ticket = ticketRepository.save(ticket);

        registrarHistorial(ticket, actual.name(), nuevoEstado.name(), quienCambia);

        // La solución queda guardada en el chat del ticket (misma transacción): si algo falla,
        // no se cambia el estado sin dejar la solución registrada, ni al revés.
        if (requiereSolucion) {
            chatService.registrarSolucion(ticket, comentarioSolucion, quienCambia);
        }

        eventPublisher.publishEvent(new TicketEstadoCambiadoEvent(ticket.getId(), nuevoEstado.name(), comentarioSolucion));
        transmisor.ticket(ticket.getCodigoSeguimiento(), TicketResponse.desde(ticket));

        return ticket;
    }

    @Transactional
    public Ticket calificarSatisfaccion(UUID codigo, int calificacion, String comentario) {
        Ticket ticket = buscarPorCodigoSeguimiento(codigo);

        boolean estaCerrado = ticket.getEstado() == EstadoTicket.RESUELTO || ticket.getEstado() == EstadoTicket.CERRADO;
        if (!estaCerrado) {
            throw new BusinessException("Solo se puede calificar un ticket resuelto o cerrado");
        }

        // UPDATE directo: calificar no cuenta como actividad (no toca fechaActualizacion, así no
        // reinicia el plazo del cierre automático).
        ticketRepository.guardarCalificacion(ticket.getId(), calificacion, comentario);
        Ticket actualizado = buscarPorCodigoSeguimiento(codigo);
        transmisor.ticket(actualizado.getCodigoSeguimiento(), TicketResponse.desde(actualizado));
        return actualizado;
    }

    // ---------- Reglas de estado y asignación ----------

    /** A qué estados se puede pasar desde cada uno. CERRADO es definitivo. */
    private static final Map<EstadoTicket, Set<EstadoTicket>> TRANSICIONES = Map.of(
            EstadoTicket.NUEVO, EnumSet.of(EstadoTicket.EN_PROGRESO, EstadoTicket.RESUELTO, EstadoTicket.CERRADO),
            EstadoTicket.EN_PROGRESO, EnumSet.of(EstadoTicket.RESUELTO, EstadoTicket.CERRADO),
            EstadoTicket.RESUELTO, EnumSet.of(EstadoTicket.EN_PROGRESO, EstadoTicket.CERRADO), // reabrir o cerrar
            EstadoTicket.CERRADO, EnumSet.noneOf(EstadoTicket.class)
    );

    /**
     * Un técnico solo cambia el estado de SUS tickets; si el ticket todavía no tiene a nadie,
     * al trabajarlo lo toma (y la IA deja de responder en el chat). El administrador puede
     * cambiar cualquiera. quien == null es el sistema (cierre automático).
     */
    private void exigirResponsable(Ticket ticket, Usuario quien) {
        if (quien == null || quien.getRol() == RolUsuario.ADMIN) {
            return;
        }
        Usuario asignado = ticket.getAsignadoA();
        if (asignado == null) {
            asignar(ticket, quien, quien);
        } else if (!esElMismo(asignado, quien)) {
            throw new BusinessException("Este ticket está asignado a " + asignado.getNombre()
                    + ": solo esa persona o un administrador pueden cambiar su estado.");
        }
    }

    /** Cambia el técnico y deja constancia en historial_asignaciones. */
    private void asignar(Ticket ticket, Usuario nuevo, Usuario quienAsigna) {
        historialAsignacionRepository.save(HistorialAsignacion.builder()
                .ticket(ticket)
                .asignadoAnterior(ticket.getAsignadoA())
                .asignadoA(nuevo)
                .asignadoPor(quienAsigna)
                .build());
        ticket.setAsignadoA(nuevo);
    }

    private Ticket guardarYTransmitir(Ticket ticket) {
        Ticket guardado = ticketRepository.save(ticket);
        transmisor.ticket(guardado.getCodigoSeguimiento(), TicketResponse.desde(guardado));
        return guardado;
    }

    private static boolean esElMismo(Usuario a, Usuario b) {
        return a != null && b != null && a.getId().equals(b.getId());
    }

    private static String nombre(EstadoTicket estado) {
        return estado.name().toLowerCase().replace('_', ' ');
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
