package com.helpdeskai.tickets.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * Formulario público de creación de tickets. Los @Size coinciden con el largo de las
 * columnas de la BD (así el error es un 400 claro y no un fallo de la base) y acotan
 * cuánto texto se envía a la IA en cada análisis.
 */
@Getter
@Setter
public class CrearTicketRequest {

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 120, message = "El nombre admite como máximo 120 caracteres")
    private String nombreSolicitante;

    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "El correo no es válido")
    @Size(max = 150, message = "El correo admite como máximo 150 caracteres")
    private String emailSolicitante;

    // Opcional; si se envía, celular peruano: 9 dígitos que empiezan con 9.
    @Pattern(regexp = "(9\\d{8})?", message = "El celular debe tener 9 dígitos y empezar con 9")
    private String telefonoSolicitante;

    @NotBlank(message = "El título es obligatorio")
    @Size(max = 150, message = "El título admite como máximo 150 caracteres")
    private String titulo;

    @NotBlank(message = "La descripción es obligatoria")
    @Size(max = 5000, message = "La descripción admite como máximo 5000 caracteres")
    private String descripcion;

    private Long categoriaId;

    // Ley 29733: sin el consentimiento informado no se pueden tratar los datos personales.
    @NotNull(message = "Debes aceptar la política de privacidad para enviar el ticket")
    @AssertTrue(message = "Debes aceptar la política de privacidad para enviar el ticket")
    private Boolean aceptaPrivacidad;
}
