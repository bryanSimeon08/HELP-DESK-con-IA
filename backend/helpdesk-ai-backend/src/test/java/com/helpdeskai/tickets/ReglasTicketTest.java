package com.helpdeskai.tickets;

import com.helpdeskai.common.BusinessException;
import com.helpdeskai.historial.HistorialAsignacion;
import com.helpdeskai.historial.HistorialAsignacionRepository;
import com.helpdeskai.usuarios.RolUsuario;
import com.helpdeskai.usuarios.Usuario;
import com.helpdeskai.usuarios.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Reglas de estado, de asignación de técnicos y de calificación de un ticket. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:reglas;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class ReglasTicketTest {

    private static final String SOLUCION = "Se reinició el equipo";

    @Autowired private TicketService ticketService;
    @Autowired private TicketRepository ticketRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private HistorialAsignacionRepository historialAsignaciones;
    @Autowired private JdbcTemplate jdbc;

    private Usuario ana;
    private Usuario luis;
    private Usuario admin;
    private Ticket ticket;

    @BeforeEach
    void datos() {
        ana = usuario("Ana", RolUsuario.TECNICO, true);
        luis = usuario("Luis", RolUsuario.TECNICO, true);
        admin = usuario("Admin", RolUsuario.ADMIN, true);
        ticket = ticketRepository.save(Ticket.builder().titulo("Impresora").descripcion("No imprime").build());
    }

    private Usuario usuario(String nombre, RolUsuario rol, boolean activo) {
        return usuarioRepository.save(Usuario.builder().nombre(nombre)
                .email(nombre.toLowerCase() + System.nanoTime() + "@smarthelp.com")
                .passwordHash("x").rol(rol).activo(activo).build());
    }

    private Ticket recargar() {
        return ticketRepository.buscarPorIdConRelaciones(ticket.getId()).orElseThrow();
    }

    // ---------- Transiciones de estado ----------

    @Test
    void unTicketCerradoYaNoCambiaDeEstado() {
        ticketService.cambiarEstado(ticket.getId(), EstadoTicket.CERRADO, SOLUCION, admin);

        BusinessException error = assertThrows(BusinessException.class,
                () -> ticketService.cambiarEstado(ticket.getId(), EstadoTicket.EN_PROGRESO, null, admin));
        assertTrue(error.getMessage().contains("cerrado"));
    }

    @Test
    void noSePuedeVolverANuevoNiRepetirElMismoEstado() {
        ticketService.cambiarEstado(ticket.getId(), EstadoTicket.EN_PROGRESO, null, admin);

        assertThrows(BusinessException.class,
                () -> ticketService.cambiarEstado(ticket.getId(), EstadoTicket.NUEVO, null, admin));
        assertThrows(BusinessException.class,
                () -> ticketService.cambiarEstado(ticket.getId(), EstadoTicket.EN_PROGRESO, null, admin));
    }

    @Test
    void unTicketResueltoSePuedeReabrir() {
        ticketService.cambiarEstado(ticket.getId(), EstadoTicket.RESUELTO, SOLUCION, admin);
        ticketService.cambiarEstado(ticket.getId(), EstadoTicket.EN_PROGRESO, null, admin);

        assertEquals(EstadoTicket.EN_PROGRESO, recargar().getEstado());
    }

    // ---------- Quién puede cambiar el estado ----------

    @Test
    void unTecnicoNoCambiaElEstadoDeUnTicketDeOtro() {
        ticketService.tomar(ticket.getId(), ana);

        BusinessException error = assertThrows(BusinessException.class,
                () -> ticketService.cambiarEstado(ticket.getId(), EstadoTicket.EN_PROGRESO, null, luis));
        assertTrue(error.getMessage().contains("Ana"));

        // El administrador sí puede.
        ticketService.cambiarEstado(ticket.getId(), EstadoTicket.EN_PROGRESO, null, admin);
        assertEquals(EstadoTicket.EN_PROGRESO, recargar().getEstado());
    }

    @Test
    void siElTicketEstaLibreElTecnicoQueLoTrabajaLoToma() {
        ticketService.cambiarEstado(ticket.getId(), EstadoTicket.EN_PROGRESO, null, luis);

        assertEquals("Luis", recargar().getAsignadoA().getNombre());
        assertEquals(1, historialAsignaciones.findByTicketIdOrderByIdAsc(ticket.getId()).size());
    }

    // ---------- Tomar y asignar ----------

    @Test
    void noSePuedeTomarUnTicketQueYaTieneTecnico() {
        ticketService.tomar(ticket.getId(), ana);

        BusinessException error = assertThrows(BusinessException.class, () -> ticketService.tomar(ticket.getId(), luis));
        assertTrue(error.getMessage().contains("Ana"));
        assertEquals("Ana", recargar().getAsignadoA().getNombre());

        // Volver a tomar el propio no hace nada (ni duplica el historial).
        ticketService.tomar(ticket.getId(), ana);
        assertEquals(1, historialAsignaciones.findByTicketIdOrderByIdAsc(ticket.getId()).size());
    }

    @Test
    void soloSeAsignaATecnicosActivos() {
        Usuario inactivo = usuario("Pedro", RolUsuario.TECNICO, false);

        assertThrows(BusinessException.class, () -> ticketService.asignarTecnico(ticket.getId(), inactivo.getId(), admin));
        assertThrows(BusinessException.class, () -> ticketService.asignarTecnico(ticket.getId(), admin.getId(), admin));
        assertNull(recargar().getAsignadoA());
    }

    @Test
    void cadaAsignacionQuedaEnElHistorial() {
        ticketService.tomar(ticket.getId(), ana);
        ticketService.asignarTecnico(ticket.getId(), luis.getId(), admin);

        List<HistorialAsignacion> historial = historialAsignaciones.findByTicketIdOrderByIdAsc(ticket.getId());
        assertEquals(2, historial.size());
        // Se leen los ids (las relaciones son lazy y la sesión ya se cerró).
        assertNull(historial.get(0).getAsignadoAnterior());
        assertEquals(ana.getId(), historial.get(0).getAsignadoA().getId());
        assertEquals(ana.getId(), historial.get(0).getAsignadoPor().getId());
        assertEquals(ana.getId(), historial.get(1).getAsignadoAnterior().getId());
        assertEquals(luis.getId(), historial.get(1).getAsignadoA().getId());
        assertEquals(admin.getId(), historial.get(1).getAsignadoPor().getId());
    }

    @Test
    void unTicketCerradoNoSeTomaNiSeReasigna() {
        ticketService.cambiarEstado(ticket.getId(), EstadoTicket.CERRADO, SOLUCION, admin);

        assertThrows(BusinessException.class, () -> ticketService.tomar(ticket.getId(), ana));
        assertThrows(BusinessException.class, () -> ticketService.asignarTecnico(ticket.getId(), ana.getId(), admin));
    }

    // ---------- Calificación ----------

    @Test
    void calificarNoReiniciaElPlazoDelCierreAutomatico() {
        ticketService.cambiarEstado(ticket.getId(), EstadoTicket.RESUELTO, SOLUCION, admin);
        // Simula que se resolvió hace 5 días.
        OffsetDateTime haceCincoDias = OffsetDateTime.now().minusDays(5);
        jdbc.update("update tickets set fecha_actualizacion = ? where id = ?", haceCincoDias, ticket.getId());

        // En H2 el código de seguimiento no lo genera la base: se pone a mano para buscar por él.
        java.util.UUID codigo = java.util.UUID.randomUUID();
        jdbc.update("update tickets set codigo_seguimiento = ? where id = ?", codigo, ticket.getId());

        Ticket calificado = ticketService.calificarSatisfaccion(codigo, 5, "Muy bien");

        assertEquals(5, calificado.getCalificacionSatisfaccion());
        assertTrue(calificado.getFechaActualizacion().isBefore(OffsetDateTime.now().minusDays(4)),
                "calificar no debe cambiar fechaActualizacion");
    }
}
