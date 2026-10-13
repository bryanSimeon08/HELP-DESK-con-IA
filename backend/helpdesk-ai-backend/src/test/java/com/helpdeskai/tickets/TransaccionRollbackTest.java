package com.helpdeskai.tickets;

import com.helpdeskai.common.ResourceNotFoundException;
import com.helpdeskai.solicitantes.SolicitanteRepository;
import com.helpdeskai.tickets.dto.CrearTicketRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Atomicidad (la "A" de ACID) de @Transactional: crearTicketComoInvitado primero guarda
 * al solicitante y DESPUÉS valida la categoría. Si la categoría no existe se lanza una
 * RuntimeException y Spring revierte TODO, incluido el solicitante que ya se había insertado.
 *
 * Este test NO es @Transactional a propósito: así se observa el commit/rollback real del servicio.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:rollback;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class TransaccionRollbackTest {

    @Autowired private TicketService ticketService;
    @Autowired private TicketRepository ticketRepository;
    @Autowired private SolicitanteRepository solicitanteRepository;

    @Test
    void siFallaLaValidacionSeRevierteTodo() {
        long solicitantesAntes = solicitanteRepository.count();
        long ticketsAntes = ticketRepository.count();

        CrearTicketRequest request = new CrearTicketRequest();
        request.setNombreSolicitante("Ana Torres");
        request.setEmailSolicitante("ana@empresa.com");
        request.setTitulo("No tengo acceso");
        request.setDescripcion("No puedo entrar al sistema");
        request.setCategoriaId(9999L); // no existe → ResourceNotFoundException

        assertThrows(ResourceNotFoundException.class, () -> ticketService.crearTicketComoInvitado(request));

        assertEquals(solicitantesAntes, solicitanteRepository.count(), "el solicitante debió revertirse (rollback)");
        assertEquals(ticketsAntes, ticketRepository.count());
    }
}
