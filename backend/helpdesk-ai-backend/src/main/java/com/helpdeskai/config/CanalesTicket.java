package com.helpdeskai.config;

import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Nombres de los canales STOMP (WebSocket) de cada ticket.
 *
 * Usan el CÓDIGO DE SEGUIMIENTO (UUID aleatorio) y no el id numérico del ticket: el código
 * solo lo conocen el solicitante (lo recibe por correo) y el personal (lo ve en la bandeja),
 * mientras que el id es secuencial y cualquiera podría recorrer 1, 2, 3... para espiar
 * conversaciones ajenas.
 */
public final class CanalesTicket {

    private static final String PREFIJO = "/topic/seguimiento/";

    /**
     * Única forma de suscripción aceptada: un código UUID exacto (en minúsculas, como lo
     * genera UUID.toString()). Rechaza comodines como "/topic/**", que el broker simple
     * interpretaría como "suscribirme a TODOS los canales".
     */
    static final Pattern SUSCRIPCION_PERMITIDA = Pattern.compile(
            "^/topic/seguimiento/[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}(/adjuntos|/ticket)?$");

    private CanalesTicket() {
    }

    /** Mensajes nuevos del chat del ticket. */
    public static String comentarios(UUID codigoSeguimiento) {
        return PREFIJO + codigoSeguimiento;
    }

    /** Archivos nuevos adjuntados al ticket. */
    public static String adjuntos(UUID codigoSeguimiento) {
        return PREFIJO + codigoSeguimiento + "/adjuntos";
    }

    /** El ticket cambió (estado, técnico, prioridad, SLA, calificación): se envía completo. */
    public static String ticket(UUID codigoSeguimiento) {
        return PREFIJO + codigoSeguimiento + "/ticket";
    }
}
