package com.helpdeskai.usuarios.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.helpdeskai.usuarios.RolUsuario;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CrearUsuarioRequest {

    @NotBlank(message = "El nombre es obligatorio")
    @Size(min = 3, max = 120, message = "El nombre debe tener entre 3 y 120 caracteres")
    private String nombre;

    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "El correo no tiene un formato válido")
    @Size(max = 150, message = "El correo admite como máximo 150 caracteres")
    private String email;

    // BCrypt solo usa los primeros 72 bytes: más largo no aporta seguridad y Spring lo rechaza.
    @NotBlank(message = "La contraseña es obligatoria")
    @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres")
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).*$", message = "La contraseña debe tener al menos una letra y un número")
    private String password;

    @NotBlank(message = "Confirma la contraseña")
    private String confirmarPassword;

    @NotNull(message = "El rol es obligatorio")
    private RolUsuario rol;

    /** Validación cruzada: mira dos campos a la vez. El error llega con la clave "passwordsCoinciden". */
    @JsonIgnore
    @AssertTrue(message = "Las contraseñas no coinciden")
    public boolean isPasswordsCoinciden() {
        return password == null || confirmarPassword == null || password.equals(confirmarPassword);
    }
}
