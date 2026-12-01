package com.helpdeskai.privacidad;

import com.helpdeskai.solicitantes.SolicitanteRepository;
import com.helpdeskai.tickets.EstadoTicket;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

/**
 * Fin del plazo de conservación (Ley 29733: los datos se guardan solo el tiempo necesario).
 * Cada noche reemplaza nombre, correo y celular de los solicitantes cuyos tickets están CERRADOS
 * desde hace más de {@code app.privacidad.meses-retencion} meses. Los tickets quedan para las
 * estadísticas, pero ya no identifican a nadie. Con 0 meses la tarea no hace nada.
 *
 * Limitación conocida: el texto libre (descripción, mensajes del chat, adjuntos) no se modifica.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AnonimizacionSolicitantes {

    private final SolicitanteRepository solicitanteRepository;
    private final PoliticaPrivacidad politica;

    @Scheduled(cron = "${app.privacidad.cron-anonimizacion:0 0 4 * * *}")
    public void ejecutar() {
        try {
            int anonimizados = anonimizarVencidos();
            if (anonimizados > 0) {
                log.info("Privacidad: {} solicitante(s) anonimizados (tickets cerrados hace más de {} meses)",
                        anonimizados, politica.mesesRetencion());
            }
        } catch (Exception e) {
            log.error("Falló la anonimización de solicitantes; se reintentará en la próxima ejecución", e);
        }
    }

    @Transactional
    public int anonimizarVencidos() {
        if (politica.mesesRetencion() <= 0) {
            return 0;
        }
        OffsetDateTime ahora = OffsetDateTime.now();
        return solicitanteRepository.anonimizarConTicketsCerradosAntesDe(
                ahora.minusMonths(politica.mesesRetencion()), EstadoTicket.CERRADO, ahora);
    }
}
