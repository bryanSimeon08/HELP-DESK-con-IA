package com.helpdeskai.ia.dto;

import com.helpdeskai.ia.FeedbackTecnico;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class FeedbackRequest {

    @NotNull(message = "Debe indicar ACEPTADO o CORREGIDO")
    private FeedbackTecnico feedback;
}
