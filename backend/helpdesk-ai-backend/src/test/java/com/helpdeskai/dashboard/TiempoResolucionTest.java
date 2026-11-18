package com.helpdeskai.dashboard;

import com.helpdeskai.historial.HistorialEstado;
import com.helpdeskai.historial.HistorialEstadoRepository;
import com.helpdeskai.tickets.EstadoTicket;
import com.helpdeskai.tickets.Ticket;
import com.helpdeskai.tickets.TicketRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * El tiempo de resolución se mide hasta la PRIMERA vez que el ticket se resolvió, según el
 * historial, y no hasta su última edición (antes el cierre automático o la calificación,
 * días después, inflaban el promedio).
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:dashboard;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class TiempoResolucionTest {

    @Autowired private DashboardService dashboardService;
    @Autowired private TicketRepository ticketRepository;
    @Autowired private HistorialEstadoRepository historialRepository;
    @Autowired private JdbcTemplate jdbc;

    private HistorialEstado cambio(Ticket ticket, String de, String a) {
        return historialRepository.save(HistorialEstado.builder().ticket(ticket).estadoAnterior(de).estadoNuevo(a).build());
    }

    @Test
    void midePorElHistorialYNoPorLaUltimaEdicion() {
        OffsetDateTime creado = OffsetDateTime.now().minusDays(10);
        Ticket ticket = ticketRepository.save(Ticket.builder().titulo("VPN").descripcion("No conecta")
                .estado(EstadoTicket.CERRADO).build());

        // Se resolvió 6 horas después de crearse y se cerró solo 7 días más tarde.
        HistorialEstado resuelto = cambio(ticket, "EN_PROGRESO", "RESUELTO");
        HistorialEstado cerrado = cambio(ticket, "RESUELTO", "CERRADO");
        jdbc.update("update tickets set fecha_creacion = ?, fecha_actualizacion = ? where id = ?",
                creado, creado.plusDays(7), ticket.getId());
        jdbc.update("update historial_estados set fecha = ? where id = ?", creado.plusHours(6), resuelto.getId());
        jdbc.update("update historial_estados set fecha = ? where id = ?", creado.plusDays(7), cerrado.getId());

        assertEquals(6.0, dashboardService.resumen().getTiempoPromedioResolucionHoras());
    }
}
