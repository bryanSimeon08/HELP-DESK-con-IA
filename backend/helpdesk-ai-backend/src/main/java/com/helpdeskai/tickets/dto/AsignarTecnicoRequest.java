package com.helpdeskai.tickets.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AsignarTecnicoRequest {

    @NotNull(message = "Debe indicar el id del técnico")
    private Long tecnicoId;
}
