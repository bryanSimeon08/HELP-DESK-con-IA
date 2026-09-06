package com.helpdeskai.dashboard;

import com.helpdeskai.dashboard.dto.ConteoDto;
import com.helpdeskai.dashboard.dto.DashboardResumen;
import com.helpdeskai.ia.AnalisisIA;
import com.helpdeskai.ia.AnalisisIARepository;
import com.helpdeskai.ia.FeedbackTecnico;
import com.helpdeskai.tickets.EstadoTicket;
import com.helpdeskai.tickets.Ticket;
import com.helpdeskai.tickets.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final TicketRepository ticketRepository;
    private final AnalisisIARepository analisisIARepository;

    @Transactional(readOnly = true)
    public DashboardResumen resumen() {
        List<Ticket> tickets = ticketRepository.findAll();
        List<AnalisisIA> analisis = analisisIARepository.findAll();

        long abiertos = tickets.stream()
                .filter(t -> t.getEstado() == EstadoTicket.NUEVO || t.getEstado() == EstadoTicket.EN_PROGRESO)
                .count();
        long resueltos = tickets.stream()
                .filter(t -> t.getEstado() == EstadoTicket.RESUELTO || t.getEstado() == EstadoTicket.CERRADO)
                .count();
        long sinAsignar = tickets.stream()
                .filter(t -> t.getAsignadoA() == null && t.getEstado() != EstadoTicket.CERRADO)
                .count();

        java.time.OffsetDateTime ahora = java.time.OffsetDateTime.now();
        long vencidos = tickets.stream()
                .filter(t -> t.getEstado() != EstadoTicket.RESUELTO && t.getEstado() != EstadoTicket.CERRADO)
                .filter(t -> t.getSlaVencimiento() != null && t.getSlaVencimiento().isBefore(ahora))
                .count();

        List<Integer> calificaciones = tickets.stream()
                .map(Ticket::getCalificacionSatisfaccion)
                .filter(c -> c != null)
                .toList();
        Double calificacionPromedio = calificaciones.isEmpty()
                ? null
                : Math.round(calificaciones.stream().mapToInt(Integer::intValue).average().orElse(0) * 10) / 10.0;

        double tiempoPromedio = tickets.stream()
                .filter(t -> (t.getEstado() == EstadoTicket.RESUELTO || t.getEstado() == EstadoTicket.CERRADO)
                        && t.getFechaCreacion() != null && t.getFechaActualizacion() != null)
                .mapToLong(t -> Duration.between(t.getFechaCreacion(), t.getFechaActualizacion()).toMinutes())
                .average()
                .orElse(0) / 60.0;

        List<ConteoDto> porEstado = contarPor(tickets, t -> t.getEstado().name());
        List<ConteoDto> porPrioridad = contarPor(tickets, t -> t.getPrioridad().name());
        List<ConteoDto> porCategoria = contarPor(
                tickets.stream().filter(t -> t.getCategoria() != null).toList(),
                t -> t.getCategoria().getNombre()
        );
        List<ConteoDto> cargaPorTecnico = contarPor(
                tickets.stream().filter(t -> t.getAsignadoA() != null).toList(),
                t -> t.getAsignadoA().getNombre()
        );

        long aceptados = analisis.stream().filter(a -> a.getFeedbackTecnico() == FeedbackTecnico.ACEPTADO).count();
        long corregidos = analisis.stream().filter(a -> a.getFeedbackTecnico() == FeedbackTecnico.CORREGIDO).count();
        long pendientes = analisis.stream().filter(a -> a.getFeedbackTecnico() == FeedbackTecnico.PENDIENTE).count();
        long evaluados = aceptados + corregidos;
        double efectividad = evaluados == 0 ? 0 : (aceptados * 100.0) / evaluados;

        return DashboardResumen.builder()
                .totalTickets(tickets.size())
                .ticketsAbiertos(abiertos)
                .ticketsResueltos(resueltos)
                .ticketsSinAsignar(sinAsignar)
                .ticketsVencidos(vencidos)
                .tiempoPromedioResolucionHoras(Math.round(tiempoPromedio * 10) / 10.0)
                .calificacionSatisfaccionPromedio(calificacionPromedio)
                .totalCalificaciones(calificaciones.size())
                .porEstado(porEstado)
                .porPrioridad(porPrioridad)
                .porCategoria(porCategoria)
                .cargaPorTecnico(cargaPorTecnico)
                .iaAceptados(aceptados)
                .iaCorregidos(corregidos)
                .iaPendientes(pendientes)
                .iaPorcentajeEfectividad(Math.round(efectividad * 10) / 10.0)
                .build();
    }

    private List<ConteoDto> contarPor(List<Ticket> tickets, java.util.function.Function<Ticket, String> clasificador) {
        Map<String, Long> agrupado = tickets.stream()
                .collect(Collectors.groupingBy(clasificador, Collectors.counting()));

        return agrupado.entrySet().stream()
                .map(e -> new ConteoDto(e.getKey(), e.getValue()))
                .sorted(Comparator.comparingLong(ConteoDto::getCantidad).reversed())
                .toList();
    }
}
