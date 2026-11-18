import { AbstractControl, ValidationErrors, ValidatorFn } from '@angular/forms';

// Validadores propios. Cada uno devuelve null si el valor es correcto o un objeto con la
// clave del error ({ celularInvalido: true }) que luego aparece en control.errors.
// El valor vacío se deja pasar: de eso se encarga Validators.required.

/** Celular peruano: 9 dígitos que empiezan con 9 (misma regla que @Pattern en Spring Boot). */
export function celularPeruValidator(control: AbstractControl): ValidationErrors | null {
  const valor = (control.value as string | null)?.trim();
  if (!valor) return null;
  return /^9\d{8}$/.test(valor) ? null : { celularInvalido: true };
}

/** Código de seguimiento: un UUID como 35ee11bd-1262-4f2e-885f-4cafb9f9e323. */
export function codigoSeguimientoValidator(control: AbstractControl): ValidationErrors | null {
  const valor = (control.value as string | null)?.trim();
  if (!valor) return null;
  return /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(valor)
    ? null
    : { codigoInvalido: true };
}

/** Rechaza textos que solo tienen espacios (required los aceptaría). */
export function noSoloEspaciosValidator(control: AbstractControl): ValidationErrors | null {
  const valor = control.value as string | null;
  if (!valor) return null;
  return valor.trim().length === 0 ? { soloEspacios: true } : null;
}

/** Contraseña con al menos una letra y un número (misma regla que el backend). */
export function passwordFuerteValidator(control: AbstractControl): ValidationErrors | null {
  const valor = control.value as string | null;
  if (!valor) return null;
  return /[A-Za-z]/.test(valor) && /\d/.test(valor) ? null : { passwordDebil: true };
}

/**
 * Validador de GRUPO (cruzado): dos campos deben ser iguales. Se coloca en el FormGroup,
 * por eso el error se lee con form.hasError('camposDistintos'), no en un control.
 */
export function camposIgualesValidator(campo: string, confirmacion: string): ValidatorFn {
  return (grupo: AbstractControl): ValidationErrors | null => {
    const valor = grupo.get(campo)?.value;
    const repetido = grupo.get(confirmacion)?.value;
    if (!repetido) return null;
    return valor === repetido ? null : { camposDistintos: true };
  };
}
