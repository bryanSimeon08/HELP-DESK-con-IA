import { AbstractControl, FormGroup } from '@angular/forms';
import { erroresDeCampo, mensajeError } from './mensaje-error';

/**
 * Integra los errores del servidor con el formulario (semana 13, parte C):
 * cada clave de "errores" que coincide con un control (dni, email...) se marca en ese control
 * como { servidor: mensaje }, así el mensaje aparece justo debajo de su campo.
 *
 * @param alias nombres distintos entre la API y el formulario (p. ej. passwordsCoinciden → confirmarPassword)
 * @returns el mensaje general para mostrar arriba del formulario
 */
export function aplicarErroresDelServidor(
  form: FormGroup,
  err: unknown,
  alias: Record<string, string> = {},
): string {
  const errores = erroresDeCampo(err);
  let sinCampo = false;

  for (const [campoApi, mensaje] of Object.entries(errores)) {
    const control = form.get(alias[campoApi] ?? campoApi);
    if (control) {
      control.setErrors({ ...control.errors, servidor: mensaje });
      control.markAsTouched();
    } else {
      sinCampo = true;
    }
  }

  // Si todos los errores quedaron en su campo, el mensaje general solo resume.
  return Object.keys(errores).length > 0 && !sinCampo
    ? 'Revisa los campos marcados.'
    : mensajeError(err, 'No se pudo completar la operación.');
}

/** Regla de oro para mostrar un error: el campo es inválido y el usuario ya lo tocó. */
export function debeMostrarError(control: AbstractControl | null): boolean {
  return !!control && control.invalid && control.touched;
}

/** Un mensaje claro por cada tipo de error: específico, en lenguaje del usuario y que diga cómo corregir. */
export function mensajeDeControl(control: AbstractControl | null): string {
  const e = control?.errors;
  if (!e) return '';
  if (e['servidor']) return e['servidor'];
  if (e['required']) return 'Este campo es obligatorio.';
  if (e['soloEspacios']) return 'No puede contener solo espacios.';
  if (e['minlength']) return `Debe tener al menos ${e['minlength'].requiredLength} caracteres.`;
  if (e['maxlength']) return `Admite como máximo ${e['maxlength'].requiredLength} caracteres.`;
  if (e['email']) return 'Ingresa un correo válido, por ejemplo: ana@correo.com';
  if (e['celularInvalido']) return 'El celular debe tener 9 dígitos y empezar con 9.';
  if (e['codigoInvalido']) return 'El código tiene el formato xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx.';
  if (e['passwordDebil']) return 'Debe incluir al menos una letra y un número.';
  if (e['min']) return `El valor mínimo es ${e['min'].min}.`;
  if (e['max']) return `El valor máximo es ${e['max'].max}.`;
  return 'El valor ingresado no es válido.';
}
