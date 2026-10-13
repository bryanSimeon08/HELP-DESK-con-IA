package com.helpdeskai.tickets;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Tarea nocturna: cierra los tickets que quedaron RESUELTOS sin actividad durante
 * varios días (el solicitante no reabrió el caso). Usa el UPDATE masivo con @Modifying
 * de TicketRepository dentro de la transacción de TicketService.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CierreAutomaticoTickets {

    private final TicketService ticketService;

    @Value("${app.tickets.dias-cierre-automatico:7}")
    private int diasCierreAutomatico;

    @Scheduled(cron = "${app.tickets.cron-cierre-automatico:0 0 3 * * *}")
    public void ejecutar() {
        try {
            // usuario null = cambio hecho por el sistema, no por una persona
            int cerrados = ticketService.cerrarResueltosInactivos(diasCierreAutomatico, null);
            log.info("Cierre automático: {} ticket(s) resueltos hace más de {} días pasaron a CERRADO", cerrados, diasCierreAutomatico);
        } catch (Exception e) {
            log.error("Falló el cierre automático de tickets; la transacción se revirtió", e);
        }
    }
}
