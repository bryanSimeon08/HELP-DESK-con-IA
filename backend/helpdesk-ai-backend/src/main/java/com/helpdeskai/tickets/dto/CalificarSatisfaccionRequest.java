package com.helpdeskai.tickets.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CalificarSatisfaccionRequest {

    @NotNull(message = "Debe indicar una calificación")
    @Min(1)
    @Max(5)
    private Integer calificacion;

    @Size(max = 1000, message = "El comentario admite como máximo 1000 caracteres")
    private String comentario;
}
