package com.helpdeskai.usuarios.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CambiarEstadoUsuarioRequest {

    @NotNull
    private Boolean activo;
}
