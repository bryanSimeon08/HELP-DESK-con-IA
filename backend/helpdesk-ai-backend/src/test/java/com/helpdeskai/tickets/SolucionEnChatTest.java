package com.helpdeskai.tickets;

import com.helpdeskai.comentarios.AutorTipo;
import com.helpdeskai.comentarios.Comentario;
import com.helpdeskai.comentarios.ComentarioRepository;
import com.helpdeskai.common.BusinessException;
import com.helpdeskai.usuarios.RolUsuario;
import com.helpdeskai.usuarios.Usuario;
import com.helpdeskai.usuarios.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** La solución que documenta el técnico al resolver un ticket queda guardada en su chat. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:solucion;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class SolucionEnChatTest {

    @Autowired private TicketService ticketService;
    @Autowired private TicketRepository ticketRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private ComentarioRepository comentarioRepository;

    private Usuario tecnico;
    private Ticket ticket;

    @BeforeEach
    void datos() {
        tecnico = usuarioRepository.save(Usuario.builder()
                .nombre("Ana Técnica").email("ana" + System.nanoTime() + "@smarthelp.com").passwordHash("x")
                .rol(RolUsuario.TECNICO).activo(true).build());
        ticket = ticketRepository.save(Ticket.builder().titulo("Sin internet").descripcion("No hay red en la oficina").build());
    }

    @Test
    void alResolverLaSolucionQuedaComoMensajeDelTecnico() {
        ticketService.cambiarEstado(ticket.getId(), EstadoTicket.RESUELTO, "  Reinicié el router.\nYa hay red.  ", tecnico);

        List<Comentario> chat = comentarioRepository.findByTicketIdOrderByFechaAsc(ticket.getId());
        assertEquals(1, chat.size());
        assertEquals(AutorTipo.TECNICO, chat.get(0).getAutorTipo());
        assertEquals(tecnico.getId(), chat.get(0).getAutorId());
        assertEquals("Solución aplicada: Reinicié el router.\nYa hay red.", chat.get(0).getMensaje());
    }

    @Test
    void sinSolucionNoSePuedeResolverYNoSeGuardaNada() {
        assertThrows(BusinessException.class,
                () -> ticketService.cambiarEstado(ticket.getId(), EstadoTicket.RESUELTO, "   ", tecnico));

        assertTrue(comentarioRepository.findByTicketIdOrderByFechaAsc(ticket.getId()).isEmpty());
        assertEquals(EstadoTicket.NUEVO, ticketRepository.findById(ticket.getId()).orElseThrow().getEstado());
    }

    @Test
    void pasarAEnProgresoNoEscribeEnElChat() {
        ticketService.cambiarEstado(ticket.getId(), EstadoTicket.EN_PROGRESO, "texto que no corresponde", tecnico);

        assertTrue(comentarioRepository.findByTicketIdOrderByFechaAsc(ticket.getId()).isEmpty());
    }
}
