package com.helpdeskai.usuarios.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.helpdeskai.common.ClaveSegura;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/** PUT /api/perfil/clave: el usuario con sesión cambia su propia contraseña. */
@Getter
@Setter
public class CambiarClaveRequest {

    @NotBlank(message = "Escribe tu contraseña actual")
    private String claveActual;

    @ClaveSegura
    private String claveNueva;

    @NotBlank(message = "Confirma la contraseña")
    private String confirmarClave;

    @JsonIgnore
    @AssertTrue(message = "Las contraseñas no coinciden")
    public boolean isClavesCoinciden() {
        return claveNueva == null || confirmarClave == null || claveNueva.equals(confirmarClave);
    }

    @JsonIgnore
    @AssertTrue(message = "La contraseña nueva debe ser distinta de la actual")
    public boolean isClaveDistinta() {
        return claveNueva == null || claveActual == null || !claveNueva.equals(claveActual);
    }
}
