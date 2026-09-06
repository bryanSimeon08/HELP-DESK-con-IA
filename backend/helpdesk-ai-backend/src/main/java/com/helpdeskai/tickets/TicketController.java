package com.helpdeskai.tickets;

import com.helpdeskai.tickets.dto.AsignarTecnicoRequest;
import com.helpdeskai.tickets.dto.CalificarSatisfaccionRequest;
import com.helpdeskai.tickets.dto.CambiarEstadoRequest;
import com.helpdeskai.tickets.dto.CrearTicketRequest;
import com.helpdeskai.tickets.dto.TicketResponse;
import com.helpdeskai.usuarios.Usuario;
import com.helpdeskai.usuarios.UsuarioRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/tickets")
@RequiredArgsConstructor
public class TicketController {

    private final TicketService ticketService;
    private final UsuarioRepository usuarioRepository;

    // ---------- Público (sin login) ----------

    @PostMapping
    public ResponseEntity<TicketResponse> crearTicket(@Valid @RequestBody CrearTicketRequest request) {
        Ticket ticket = ticketService.crearTicketComoInvitado(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(TicketResponse.desde(ticket));
    }

    @GetMapping("/seguimiento/{codigo}")
    public TicketResponse seguimiento(@PathVariable UUID codigo) {
        return TicketResponse.desde(ticketService.buscarPorCodigoSeguimiento(codigo));
    }

    // El solicitante califica la atención una vez que su ticket está resuelto/cerrado.
    @PutMapping("/seguimiento/{codigo}/satisfaccion")
    public TicketResponse calificarSatisfaccion(@PathVariable UUID codigo, @Valid @RequestBody CalificarSatisfaccionRequest request) {
        Ticket ticket = ticketService.calificarSatisfaccion(codigo, request.getCalificacion(), request.getComentario());
        return TicketResponse.desde(ticket);
    }

    // ---------- Técnico / Administrador (requiere JWT) ----------

    @GetMapping
    public List<TicketResponse> listar() {
        return ticketService.listarTodos().stream()
                .map(TicketResponse::desde)
                .toList();
    }

    @GetMapping("/{id}")
    public TicketResponse obtener(@PathVariable Long id) {
        return TicketResponse.desde(ticketService.buscarPorId(id));
    }

    // Solo el administrador reparte la carga de trabajo del equipo.
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}/asignar")
    public TicketResponse asignarTecnico(@PathVariable Long id, @Valid @RequestBody AsignarTecnicoRequest request,
                                          Authentication authentication) {
        Usuario quienAsigna = usuarioActual(authentication);
        Ticket ticket = ticketService.asignarTecnico(id, request.getTecnicoId(), quienAsigna);
        return TicketResponse.desde(ticket);
    }

    // El propio técnico toma el ticket. Este es el punto en el que la IA dejar
    // de responder automáticamente en el chat: a partir de aquí el humano decide.
    @PutMapping("/{id}/tomar")
    public TicketResponse tomarTicket(@PathVariable Long id, Authentication authentication) {
        Usuario tecnico = usuarioActual(authentication);
        Ticket ticket = ticketService.asignarTecnico(id, tecnico.getId(), tecnico);
        return TicketResponse.desde(ticket);
    }

    @PutMapping("/{id}/estado")
    public TicketResponse cambiarEstado(@PathVariable Long id, @Valid @RequestBody CambiarEstadoRequest request,
                                         Authentication authentication) {
        Usuario quienCambia = usuarioActual(authentication);
        Ticket ticket = ticketService.cambiarEstado(id, request.getNuevoEstado(), request.getComentarioSolucion(), quienCambia);
        return TicketResponse.desde(ticket);
    }

    private Usuario usuarioActual(Authentication authentication) {
        String email = authentication.getName();
        return usuarioRepository.findByEmail(email).orElseThrow();
    }
}
