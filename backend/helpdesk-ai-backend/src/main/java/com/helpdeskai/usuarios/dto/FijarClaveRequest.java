package com.helpdeskai.usuarios.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.helpdeskai.common.ClaveSegura;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/** PUT /api/usuarios/{id}/clave: el administrador le pone una contraseña nueva a otra cuenta. */
@Getter
@Setter
public class FijarClaveRequest {

    @ClaveSegura
    private String claveNueva;

    @NotBlank(message = "Confirma la contraseña")
    private String confirmarClave;

    @JsonIgnore
    @AssertTrue(message = "Las contraseñas no coinciden")
    public boolean isClavesCoinciden() {
        return claveNueva == null || confirmarClave == null || claveNueva.equals(confirmarClave);
    }
}
