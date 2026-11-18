package com.helpdeskai.tickets.dto;

import com.helpdeskai.tickets.EstadoTicket;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CambiarEstadoRequest {

    @NotNull(message = "Debe indicar el nuevo estado")
    private EstadoTicket nuevoEstado;

    // Obligatorio solo cuando nuevoEstado = RESUELTO o CERRADO. Se guarda en el chat del ticket.
    @Size(max = 5000, message = "La solución admite como máximo 5000 caracteres")
    private String comentarioSolucion;
}
