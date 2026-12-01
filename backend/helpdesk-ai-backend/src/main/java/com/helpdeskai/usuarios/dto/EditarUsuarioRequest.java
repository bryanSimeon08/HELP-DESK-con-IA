package com.helpdeskai.usuarios.dto;

import com.helpdeskai.usuarios.RolUsuario;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** PUT /api/usuarios/{id}: datos de la cuenta (la contraseña se cambia aparte). */
@Getter
@Setter
public class EditarUsuarioRequest {

    @NotBlank(message = "El nombre es obligatorio")
    @Size(min = 3, max = 120, message = "El nombre debe tener entre 3 y 120 caracteres")
    private String nombre;

    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "El correo no tiene un formato válido")
    @Size(max = 150, message = "El correo admite como máximo 150 caracteres")
    private String email;

    @NotNull(message = "El rol es obligatorio")
    private RolUsuario rol;
}
