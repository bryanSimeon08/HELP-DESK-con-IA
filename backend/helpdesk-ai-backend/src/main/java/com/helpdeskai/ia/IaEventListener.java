package com.helpdeskai.ia;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class IaEventListener {

    private static final Logger log = LoggerFactory.getLogger(IaEventListener.class);

    private final IaAnalysisService iaAnalysisService;

    // AFTER_COMMIT: recién aquí el ticket existe de verdad en la base de datos.
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void alCrearTicket(TicketCreadoEvent evento) {
        try {
            iaAnalysisService.analizar(evento.ticketId());
        } catch (Exception e) {
            log.warn("Análisis de IA falló para el ticket {}, queda pendiente de análisis manual.",
                    evento.ticketId(), e);
        }
    }
}
