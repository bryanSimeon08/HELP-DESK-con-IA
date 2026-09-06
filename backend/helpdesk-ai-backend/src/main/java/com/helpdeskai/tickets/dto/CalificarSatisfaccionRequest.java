package com.helpdeskai.tickets.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CalificarSatisfaccionRequest {

    @NotNull(message = "Debe indicar una calificación")
    @Min(1)
    @Max(5)
    private Integer calificacion;

    private String comentario;
}
