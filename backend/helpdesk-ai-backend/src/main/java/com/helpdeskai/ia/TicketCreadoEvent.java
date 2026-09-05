package com.helpdeskai.ia;

/**
 * Se publica cuando un ticket se crea. El análisis de IA escucha este evento
 * DESPUÉS del commit de la transacción (ver IaEventListener), para no
 * arrancar la llamada a Gemini contra un ticket que todavía no existe en la BD.
 */
public record TicketCreadoEvent(Long ticketId) {
}
