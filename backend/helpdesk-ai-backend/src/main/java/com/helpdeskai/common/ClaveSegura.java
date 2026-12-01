package com.helpdeskai.common;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Reglas de una contraseña, en un solo lugar (crear usuario, cambiar la propia, restablecerla o
 * que el administrador fije una nueva). Es una restricción COMPUESTA: cada regla que falla llega
 * con su propio mensaje, igual que si las tres anotaciones estuvieran escritas en el campo.
 *
 * El frontend aplica las mismas reglas (Validators.minLength(8), maxLength(72), passwordFuerteValidator).
 */
@NotBlank(message = "La contraseña es obligatoria")
// BCrypt solo usa los primeros 72 bytes: más largo no aporta seguridad y Spring lo rechaza.
@Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres")
@Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).*$", message = "La contraseña debe tener al menos una letra y un número")
@Documented
@Constraint(validatedBy = {})
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface ClaveSegura {

    String message() default "La contraseña no cumple las reglas de seguridad";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
