package com.helpdeskai.sla;

import com.helpdeskai.tickets.PrioridadTicket;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.Map;

/**
 * Calcula la fecha límite de resolución de un ticket según su prioridad y
 * categoría. Si no hay configuración específica en sla_config (ni una regla
 * por defecto para esa prioridad), se usan estos valores de respaldo para que
 * el sistema nunca se quede sin SLA.
 */
@Service
@RequiredArgsConstructor
public class SlaService {

    private static final Map<PrioridadTicket, Integer> HORAS_RESOLUCION_DEFECTO = Map.of(
            PrioridadTicket.CRITICA, 4,
            PrioridadTicket.ALTA, 8,
            PrioridadTicket.MEDIA, 24,
            PrioridadTicket.BAJA, 72
    );

    private final SlaConfigRepository slaConfigRepository;

    public OffsetDateTime calcularVencimiento(OffsetDateTime desde, Long categoriaId, PrioridadTicket prioridad) {
        int horas = horasDeResolucion(categoriaId, prioridad);
        return desde.plusHours(horas);
    }

    private int horasDeResolucion(Long categoriaId, PrioridadTicket prioridad) {
        if (categoriaId != null) {
            var config = slaConfigRepository.findByCategoriaIdAndPrioridad(categoriaId, prioridad.name());
            if (config.isPresent()) {
                return config.get().getTiempoResolucionHoras();
            }
        }
        return slaConfigRepository.findByCategoriaIdIsNullAndPrioridad(prioridad.name())
                .map(SlaConfig::getTiempoResolucionHoras)
                .orElse(HORAS_RESOLUCION_DEFECTO.get(prioridad));
    }
}
