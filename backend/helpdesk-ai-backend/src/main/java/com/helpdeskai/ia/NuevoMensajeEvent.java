package com.helpdeskai.ia;

/**
 * Se publica cada vez que el SOLICITANTE escribe en el chat de un ticket.
 * Si el ticket aún no tiene técnico asignado, el listener de IA responde
 * automáticamente (chat complementario, no reemplaza la clasificación).
 */
public record NuevoMensajeEvent(Long ticketId) {
}
