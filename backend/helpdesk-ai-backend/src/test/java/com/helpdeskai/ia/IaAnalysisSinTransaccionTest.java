package com.helpdeskai.ia;

import com.helpdeskai.comentarios.ComentarioRepository;
import com.helpdeskai.ia.dto.AnalisisIaResultado;
import com.helpdeskai.tickets.PrioridadTicket;
import com.helpdeskai.tickets.Ticket;
import com.helpdeskai.tickets.TicketRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * La llamada a Gemini (que puede tardar varios segundos) no debe ocurrir dentro de una
 * transacción: tendría una conexión de la base ocupada todo ese tiempo.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:ia;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class IaAnalysisSinTransaccionTest {

    @MockitoBean private GeminiClient gemini;
    @Autowired private IaAnalysisService iaAnalysisService;
    @Autowired private TicketRepository ticketRepository;
    @Autowired private AnalisisIARepository analisisIARepository;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private ComentarioRepository comentarioRepository;

    @Test
    void geminiSeLlamaSinTransaccionYElResultadoSeGuarda() {
        Ticket ticket = ticketRepository.save(Ticket.builder().titulo("Sin red").descripcion("Toda la oficina sin internet").build());
        // En PostgreSQL la fecha la pone la BD; en H2 hay que ponerla a mano (la usa el cálculo del SLA).
        jdbc.update("update tickets set fecha_creacion = current_timestamp where id = ?", ticket.getId());

        AtomicBoolean habiaTransaccion = new AtomicBoolean(true);
        when(gemini.analizarTicket(any(), any(), any())).thenAnswer(invocacion -> {
            habiaTransaccion.set(TransactionSynchronizationManager.isActualTransactionActive());
            return new AnalisisIaResultado("Redes", "CRITICA", "Caída general de internet", new BigDecimal("0.92"));
        });

        iaAnalysisService.analizar(ticket.getId());

        assertFalse(habiaTransaccion.get(), "Gemini se llamó con una transacción abierta");
        Ticket analizado = ticketRepository.findById(ticket.getId()).orElseThrow();
        assertEquals(PrioridadTicket.CRITICA, analizado.getPrioridad());
        assertNotNull(analizado.getSlaVencimiento());
        assertTrue(analisisIARepository.findByTicketId(ticket.getId()).isPresent());
    }

    @Test
    void elSaludoNoRepiteElPuntoFinalDelResumen() {
        Ticket ticket = ticketRepository.save(Ticket.builder().titulo("Impresora").descripcion("No imprime").build());
        jdbc.update("update tickets set fecha_creacion = current_timestamp where id = ?", ticket.getId());
        // Gemini a veces termina el resumen con punto: el saludo no debe quedar con "..".
        when(gemini.analizarTicket(any(), any(), any())).thenReturn(
                new AnalisisIaResultado("Hardware", "MEDIA", "La impresora no imprime.", new BigDecimal("0.95")));

        iaAnalysisService.analizar(ticket.getId());

        String saludo = comentarioRepository.findByTicketIdOrderByFechaAsc(ticket.getId()).get(0).getMensaje();
        assertTrue(saludo.contains("Ya revisé tu ticket: La impresora no imprime. Un técnico"), saludo);
        assertFalse(saludo.contains(".."), saludo);
    }
}
