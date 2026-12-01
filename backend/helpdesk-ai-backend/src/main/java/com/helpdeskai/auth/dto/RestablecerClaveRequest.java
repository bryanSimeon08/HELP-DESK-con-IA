package com.helpdeskai.auth.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.helpdeskai.common.ClaveSegura;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RestablecerClaveRequest {

    @NotBlank(message = "Falta el código del enlace")
    @Size(max = 100, message = "El código del enlace no es válido")
    private String token;

    @ClaveSegura
    private String claveNueva;

    @NotBlank(message = "Confirma la contraseña")
    private String confirmarClave;

    /** El error llega con la clave "clavesCoinciden": el frontend lo muestra bajo la confirmación. */
    @JsonIgnore
    @AssertTrue(message = "Las contraseñas no coinciden")
    public boolean isClavesCoinciden() {
        return claveNueva == null || confirmarClave == null || claveNueva.equals(confirmarClave);
    }
}
