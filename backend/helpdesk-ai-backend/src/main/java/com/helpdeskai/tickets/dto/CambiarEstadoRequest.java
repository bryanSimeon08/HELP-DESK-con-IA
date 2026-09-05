package com.helpdeskai.tickets.dto;

import com.helpdeskai.tickets.EstadoTicket;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CambiarEstadoRequest {

    @NotNull(message = "Debe indicar el nuevo estado")
    private EstadoTicket nuevoEstado;

    // Obligatorio solo cuando nuevoEstado = RESUELTO o CERRADO
    private String comentarioSolucion;
}
