package com.helpdeskai.config;

import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.UUID;

/**
 * Envía por WebSocket los cambios de un ticket (mensajes, adjuntos y el propio ticket) a
 * quienes lo están mirando: el solicitante en /seguimiento y el personal en /tickets/:id.
 *
 * El envío espera a que la transacción se confirme (afterCommit): si algo falla y se hace
 * rollback, nadie ve en pantalla un mensaje o un estado que en realidad no se guardó.
 * Quien llama arma el contenido en el momento (dentro de la transacción, donde aún se
 * pueden leer las relaciones lazy) y aquí solo se decide CUÁNDO enviarlo.
 */
@Component
@RequiredArgsConstructor
public class TransmisorEnVivo {

    private final SimpMessagingTemplate messagingTemplate;

    public void comentario(UUID codigoSeguimiento, Object comentario) {
        enviar(codigoSeguimiento == null ? null : CanalesTicket.comentarios(codigoSeguimiento), comentario);
    }

    public void adjunto(UUID codigoSeguimiento, Object adjunto) {
        enviar(codigoSeguimiento == null ? null : CanalesTicket.adjuntos(codigoSeguimiento), adjunto);
    }

    /** Estado, prioridad, técnico, SLA o calificación cambiaron. */
    public void ticket(UUID codigoSeguimiento, Object ticket) {
        enviar(codigoSeguimiento == null ? null : CanalesTicket.ticket(codigoSeguimiento), ticket);
    }

    private void enviar(String destino, Object contenido) {
        // En la BD el código siempre existe; solo puede faltar en los tests con H2.
        if (destino == null) {
            return;
        }
        Runnable envio = () -> messagingTemplate.convertAndSend(destino, contenido);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    envio.run();
                }
            });
        } else {
            envio.run();
        }
    }
}
