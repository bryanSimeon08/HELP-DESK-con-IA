package com.helpdeskai.comentarios.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CrearComentarioRequest {

    @NotBlank(message = "El mensaje no puede estar vacío")
    private String mensaje;
}
