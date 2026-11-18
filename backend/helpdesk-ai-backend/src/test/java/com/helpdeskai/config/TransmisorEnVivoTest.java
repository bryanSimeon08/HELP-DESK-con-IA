package com.helpdeskai.config;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/** Lo que se envía en vivo sale solo si la transacción se confirma. */
class TransmisorEnVivoTest {

    private final SimpMessagingTemplate mensajeria = mock(SimpMessagingTemplate.class);
    private final TransmisorEnVivo transmisor = new TransmisorEnVivo(mensajeria);
    private final UUID codigo = UUID.randomUUID();

    @AfterEach
    void limpiar() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void dentroDeUnaTransaccionEsperaAlCommit() {
        TransactionSynchronizationManager.initSynchronization();

        transmisor.ticket(codigo, "ticket");
        verify(mensajeria, never()).convertAndSend(anyString(), any(Object.class));

        TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
        verify(mensajeria).convertAndSend("/topic/seguimiento/" + codigo + "/ticket", (Object) "ticket");
    }

    @Test
    void siHayRollbackNoSeEnviaNada() {
        TransactionSynchronizationManager.initSynchronization();

        transmisor.comentario(codigo, "mensaje que no se guardó");
        TransactionSynchronizationManager.getSynchronizations()
                .forEach(s -> s.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK));

        verify(mensajeria, never()).convertAndSend(anyString(), any(Object.class));
    }

    @Test
    void sinTransaccionSeEnviaAlInstante() {
        transmisor.adjunto(codigo, "archivo");
        verify(mensajeria).convertAndSend("/topic/seguimiento/" + codigo + "/adjuntos", (Object) "archivo");
    }
}
