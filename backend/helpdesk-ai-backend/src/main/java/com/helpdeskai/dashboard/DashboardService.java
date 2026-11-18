package com.helpdeskai.dashboard;

import com.helpdeskai.dashboard.dto.ConteoDto;
import com.helpdeskai.dashboard.dto.DashboardResumen;
import com.helpdeskai.ia.AnalisisIARepository;
import com.helpdeskai.ia.FeedbackTecnico;
import com.helpdeskai.tickets.EstadoTicket;
import com.helpdeskai.tickets.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Indicadores del dashboard. Cada número sale de una consulta JPQL agregada
 * (COUNT, AVG, GROUP BY) definida en los repositorios: la base de datos hace el
 * cálculo y solo viajan los resultados, no todos los tickets.
 */
@Service
@RequiredArgsConstructor
public class DashboardService {

    private static final List<EstadoTicket> ABIERTOS = List.of(EstadoTicket.NUEVO, EstadoTicket.EN_PROGRESO);
    private static final List<EstadoTicket> TERMINADOS = List.of(EstadoTicket.RESUELTO, EstadoTicket.CERRADO);

    private final TicketRepository ticketRepository;
    private final AnalisisIARepository analisisIARepository;

    @Transactional(readOnly = true)
    public DashboardResumen resumen() {
        long abiertos = ticketRepository.contarPorEstados(ABIERTOS);
        long resueltos = ticketRepository.contarPorEstados(TERMINADOS);

        Double promedio = ticketRepository.promedioCalificacion();
        Double calificacionPromedio = promedio == null ? null : redondear(promedio);

        Map<FeedbackTecnico, Long> feedback = new EnumMap<>(FeedbackTecnico.class);
        for (Object[] fila : analisisIARepository.contarPorFeedback()) {
            feedback.put((FeedbackTecnico) fila[0], (Long) fila[1]);
        }
        long aceptados = feedback.getOrDefault(FeedbackTecnico.ACEPTADO, 0L);
        long corregidos = feedback.getOrDefault(FeedbackTecnico.CORREGIDO, 0L);
        long pendientes = feedback.getOrDefault(FeedbackTecnico.PENDIENTE, 0L);
        long evaluados = aceptados + corregidos;
        double efectividad = evaluados == 0 ? 0 : (aceptados * 100.0) / evaluados;

        return DashboardResumen.builder()
                .totalTickets(ticketRepository.count())
                .ticketsAbiertos(abiertos)
                .ticketsResueltos(resueltos)
                .ticketsSinAsignar(ticketRepository.contarSinAsignar(EstadoTicket.CERRADO))
                .ticketsVencidos(ticketRepository.contarVencidos(TERMINADOS, OffsetDateTime.now()))
                .tiempoPromedioResolucionHoras(redondear(tiempoPromedioResolucionHoras()))
                .calificacionSatisfaccionPromedio(calificacionPromedio)
                .totalCalificaciones(ticketRepository.contarCalificaciones())
                .porEstado(aConteos(ticketRepository.contarAgrupadoPorEstado()))
                .porPrioridad(aConteos(ticketRepository.contarAgrupadoPorPrioridad()))
                .porCategoria(aConteos(ticketRepository.contarAgrupadoPorCategoria()))
                .cargaPorTecnico(aConteos(ticketRepository.contarAgrupadoPorTecnico()))
                .iaAceptados(aceptados)
                .iaCorregidos(corregidos)
                .iaPendientes(pendientes)
                .iaPorcentajeEfectividad(redondear(efectividad))
                .build();
    }

    // Desde que se creó el ticket hasta la primera vez que se resolvió (o cerró), según el
    // historial. La diferencia entre dos fechas no es portable en JPQL estándar, así que la
    // consulta solo trae las dos fechas y el promedio se calcula aquí.
    private double tiempoPromedioResolucionHoras() {
        List<String> nombresTerminados = TERMINADOS.stream().map(EstadoTicket::name).toList();
        return ticketRepository.fechasDeResolucion(TERMINADOS, nombresTerminados).stream()
                .mapToLong(f -> Duration.between((OffsetDateTime) f[0], (OffsetDateTime) f[1]).toMinutes())
                .average()
                .orElse(0) / 60.0;
    }

    /** Convierte filas [etiqueta, Long cantidad] de un GROUP BY en DTOs. */
    private List<ConteoDto> aConteos(List<Object[]> filas) {
        return filas.stream()
                .map(f -> new ConteoDto(String.valueOf(f[0]), (Long) f[1]))
                .toList();
    }

    private double redondear(double valor) {
        return Math.round(valor * 10) / 10.0;
    }
}
