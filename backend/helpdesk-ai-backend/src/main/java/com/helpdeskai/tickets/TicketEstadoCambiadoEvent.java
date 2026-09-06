package com.helpdeskai.tickets;

/**
 * Se publica cuando cambia el estado de un ticket, para notificar al
 * solicitante por correo (ver EmailEstadoListener) sin bloquear la respuesta HTTP.
 */
public record TicketEstadoCambiadoEvent(Long ticketId, String estadoNuevo, String comentarioSolucion) {
}
