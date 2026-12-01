package com.helpdeskai.email;

import com.helpdeskai.auth.RecuperacionClaveSolicitadaEvent;
import com.helpdeskai.ia.TicketCreadoEvent;
import com.helpdeskai.tickets.Ticket;
import com.helpdeskai.tickets.TicketEstadoCambiadoEvent;
import com.helpdeskai.tickets.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class EmailEventListener {

    private static final Logger log = LoggerFactory.getLogger(EmailEventListener.class);

    private final TicketRepository ticketRepository;
    private final EmailService emailService;

    // AFTER_COMMIT: igual que con la IA, recién aquí el ticket existe de verdad.
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(readOnly = true, propagation = Propagation.REQUIRES_NEW)
    public void alCrearTicket(TicketCreadoEvent evento) {
        try {
            Ticket ticket = ticketRepository.findById(evento.ticketId()).orElseThrow();
            if (ticket.getCreadoPorSolicitante() == null) {
                return;
            }
            emailService.enviarCodigoSeguimiento(
                    ticket.getCreadoPorSolicitante().getEmail(),
                    ticket.getCreadoPorSolicitante().getNombre(),
                    ticket.getTitulo(),
                    ticket.getCodigoSeguimiento().toString()
            );
        } catch (Exception e) {
            log.warn("No se pudo enviar el correo de seguimiento para el ticket {}", evento.ticketId(), e);
        }
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(readOnly = true, propagation = Propagation.REQUIRES_NEW)
    public void alCambiarEstado(TicketEstadoCambiadoEvent evento) {
        try {
            Ticket ticket = ticketRepository.findById(evento.ticketId()).orElseThrow();
            if (ticket.getCreadoPorSolicitante() == null) {
                return;
            }
            emailService.enviarCambioEstado(
                    ticket.getCreadoPorSolicitante().getEmail(),
                    ticket.getCreadoPorSolicitante().getNombre(),
                    ticket.getTitulo(),
                    evento.estadoNuevo(),
                    evento.comentarioSolucion(),
                    ticket.getCodigoSeguimiento().toString()
            );
        } catch (Exception e) {
            log.warn("No se pudo enviar el correo de cambio de estado para el ticket {}", evento.ticketId(), e);
        }
    }

    // Enlace para restablecer la contraseña: en segundo plano, para que la respuesta de la API
    // tarde lo mismo exista o no la cuenta.
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void alSolicitarRecuperacionClave(RecuperacionClaveSolicitadaEvent evento) {
        emailService.enviarRecuperacionClave(evento.email(), evento.nombre(), evento.enlace(), evento.minutosVigencia());
    }
}
