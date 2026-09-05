package com.helpdeskai.tickets.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CrearTicketRequest {

    @NotBlank(message = "El nombre es obligatorio")
    private String nombreSolicitante;

    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "El correo no es válido")
    private String emailSolicitante;

    private String telefonoSolicitante;

    @NotBlank(message = "El título es obligatorio")
    private String titulo;

    @NotBlank(message = "La descripción es obligatoria")
    private String descripcion;

    private Long categoriaId;
}
