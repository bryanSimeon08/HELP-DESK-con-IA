package com.helpdeskai.tickets.dto;

import com.helpdeskai.tickets.EstadoTicket;
import com.helpdeskai.tickets.PrioridadTicket;
import com.helpdeskai.tickets.Ticket;
import lombok.Builder;
import lombok.Getter;

import java.time.OffsetDateTime;

@Getter
@Builder
public class TicketResponse {

    private Long id;
    private String titulo;
    private String descripcion;
    private String categoria;
    private PrioridadTicket prioridad;
    private EstadoTicket estado;
    private String tecnicoAsignado;
    private String codigoSeguimiento;
    private OffsetDateTime fechaCreacion;
    private OffsetDateTime fechaActualizacion;

    public static TicketResponse desde(Ticket t) {
        return TicketResponse.builder()
                .id(t.getId())
                .titulo(t.getTitulo())
                .descripcion(t.getDescripcion())
                .categoria(t.getCategoria() != null ? t.getCategoria().getNombre() : null)
                .prioridad(t.getPrioridad())
                .estado(t.getEstado())
                .tecnicoAsignado(t.getAsignadoA() != null ? t.getAsignadoA().getNombre() : null)
                .codigoSeguimiento(t.getCodigoSeguimiento() != null ? t.getCodigoSeguimiento().toString() : null)
                .fechaCreacion(t.getFechaCreacion())
                .fechaActualizacion(t.getFechaActualizacion())
                .build();
    }
}
