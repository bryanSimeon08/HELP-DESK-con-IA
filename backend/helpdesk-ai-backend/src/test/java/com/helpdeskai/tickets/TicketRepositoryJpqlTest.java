package com.helpdeskai.tickets;

import com.helpdeskai.categorias.Categoria;
import com.helpdeskai.categorias.CategoriaRepository;
import com.helpdeskai.historial.HistorialEstado;
import com.helpdeskai.historial.HistorialEstadoRepository;
import com.helpdeskai.solicitantes.SolicitanteRepository;
import com.helpdeskai.usuarios.RolUsuario;
import com.helpdeskai.usuarios.Usuario;
import com.helpdeskai.usuarios.UsuarioRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Ejecuta las consultas JPQL de TicketRepository contra una base H2 en memoria
 * (el esquema lo genera Hibernate a partir de las entidades). Si alguna consulta
 * estuviera mal escrita, Spring ni siquiera levantaría este contexto.
 */
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class TicketRepositoryJpqlTest {

    private static final List<EstadoTicket> TERMINADOS = List.of(EstadoTicket.RESUELTO, EstadoTicket.CERRADO);

    @Autowired private TicketRepository ticketRepository;
    @Autowired private CategoriaRepository categoriaRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private SolicitanteRepository solicitanteRepository;
    @Autowired private HistorialEstadoRepository historialEstadoRepository;
    @Autowired private EntityManager entityManager;

    private Categoria redes;
    private Usuario juan;

    @BeforeEach
    void datosDePrueba() {
        redes = categoriaRepository.save(Categoria.builder().nombre("Redes").build());
        Categoria hardware = categoriaRepository.save(Categoria.builder().nombre("Hardware").build());
        juan = usuarioRepository.save(Usuario.builder()
                .nombre("Juan Pérez").email("juan@smarthelp.com").passwordHash("x")
                .rol(RolUsuario.TECNICO).activo(true).build());

        guardar("Sin internet en la sede", "Ninguna sucursal tiene conexión", redes, juan, EstadoTicket.EN_PROGRESO, PrioridadTicket.CRITICA);
        guardar("Impresora atascada", "La impresora del 2do piso no imprime", hardware, null, EstadoTicket.NUEVO, PrioridadTicket.BAJA);
        guardar("WiFi lento", "El wifi de la sala de reuniones es lento", redes, juan, EstadoTicket.RESUELTO, PrioridadTicket.MEDIA);
        entityManager.flush();
        entityManager.clear();
    }

    private Ticket guardar(String titulo, String descripcion, Categoria categoria, Usuario tecnico,
                           EstadoTicket estado, PrioridadTicket prioridad) {
        return ticketRepository.save(Ticket.builder()
                .titulo(titulo).descripcion(descripcion).categoria(categoria).asignadoA(tecnico)
                .estado(estado).prioridad(prioridad).build());
    }

    @Test
    void listarConRelacionesTraeCategoriaYTecnicoSinConsultasExtra() {
        List<Ticket> tickets = ticketRepository.listarConRelaciones();
        entityManager.clear(); // si las relaciones no vinieran con JOIN FETCH, esto rompería el acceso lazy

        assertEquals(3, tickets.size());
        Ticket sede = tickets.stream().filter(t -> t.getTitulo().startsWith("Sin internet")).findFirst().orElseThrow();
        assertEquals("Redes", sede.getCategoria().getNombre());
        assertEquals("Juan Pérez", sede.getAsignadoA().getNombre());
    }

    @Test
    void buscarConParametrosConNombre() {
        assertEquals(3, ticketRepository.buscar(null, null, "%%").size());
        assertEquals(1, ticketRepository.buscar(EstadoTicket.NUEVO, null, "%%").size());
        assertEquals(1, ticketRepository.buscar(null, PrioridadTicket.CRITICA, "%%").size());
        // el texto busca en título y descripción, sin distinguir mayúsculas
        assertEquals(1, ticketRepository.buscar(null, null, "%wifi%").size());
        assertEquals(1, ticketRepository.buscar(null, null, "%2do piso%").size());
        assertEquals(0, ticketRepository.buscar(EstadoTicket.NUEVO, null, "%wifi%").size());
    }

    @Test
    void agregacionesDelDashboard() {
        assertEquals(2, ticketRepository.contarPorEstados(List.of(EstadoTicket.NUEVO, EstadoTicket.EN_PROGRESO)));
        assertEquals(1, ticketRepository.contarSinAsignar(EstadoTicket.CERRADO));
        // Juan tiene 2 tickets, pero uno ya está RESUELTO
        assertEquals(1, ticketRepository.contarActivosDeTecnico(juan.getId(), TERMINADOS));
        // Ningún ticket de prueba tiene SLA definido, así que ninguno está vencido
        assertEquals(0, ticketRepository.contarVencidos(TERMINADOS, OffsetDateTime.now()));

        List<Object[]> porCategoria = ticketRepository.contarAgrupadoPorCategoria();
        assertEquals("Redes", porCategoria.get(0)[0]); // ORDER BY COUNT DESC
        assertEquals(2L, porCategoria.get(0)[1]);

        List<Object[]> porEstado = ticketRepository.contarAgrupadoPorEstado();
        assertEquals(3, porEstado.size());
        assertInstanceOf(EstadoTicket.class, porEstado.get(0)[0]);

        assertEquals(2L, ticketRepository.contarAgrupadoPorTecnico().get(0)[1]);
        assertNull(ticketRepository.promedioCalificacion());
        assertEquals(0, ticketRepository.contarCalificaciones());
    }

    @Test
    void cierreMasivoConModifyingRegistraHistorialEnLaMismaTransaccion() {
        Ticket viejo = ticketRepository.buscar(EstadoTicket.RESUELTO, null, "%%").get(0);
        entityManager.createQuery("UPDATE Ticket t SET t.fechaActualizacion = :fecha WHERE t.id = :id")
                .setParameter("fecha", OffsetDateTime.now().minusDays(10))
                .setParameter("id", viejo.getId())
                .executeUpdate();

        // El cierre masivo no usa el chat, las asignaciones, el envío en vivo ni la política de privacidad: van en null.
        TicketService servicio = new TicketService(ticketRepository, solicitanteRepository, categoriaRepository,
                usuarioRepository, historialEstadoRepository, entityManager, evento -> { }, null, null, null, null);

        int cerrados = servicio.cerrarResueltosInactivos(7, null);

        assertEquals(1, cerrados);
        assertEquals(EstadoTicket.CERRADO, ticketRepository.findById(viejo.getId()).orElseThrow().getEstado());
        List<HistorialEstado> historial = historialEstadoRepository.findByTicketIdOrderByFechaAsc(viejo.getId());
        assertEquals(1, historial.size());
        assertEquals("CERRADO", historial.get(0).getEstadoNuevo());

        // Una segunda ejecución ya no encuentra nada que cerrar.
        assertEquals(0, servicio.cerrarResueltosInactivos(7, null));
    }
}
