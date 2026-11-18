import { Component, computed, input } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { AbstractControl } from '@angular/forms';
import { startWith, switchMap } from 'rxjs';
import { debeMostrarError, mensajeDeControl } from '../../core/utils/errores-formulario';

/**
 * Mensaje de error debajo de un campo: <app-campo-error [control]="form.controls.dni" />
 *
 * Se muestra solo si el campo es inválido Y fue tocado (la regla de oro de la sesión 13).
 * control.events avisa de cada cambio de valor, de validez o de "tocado" (también de los errores
 * que pone el servidor con setErrors), y se convierte en un signal para refrescar la vista.
 */
@Component({
  selector: 'app-campo-error',
  template: `
    @if (mensaje()) {
      <div class="invalid-feedback d-block" role="alert">{{ mensaje() }}</div>
    }
  `,
})
export class CampoError {
  readonly control = input.required<AbstractControl>();

  private readonly cambios = toSignal(
    toObservable(this.control).pipe(switchMap((control) => control.events.pipe(startWith(null)))),
  );

  protected readonly mensaje = computed(() => {
    this.cambios(); // se recalcula con cada evento del control
    const control = this.control();
    return debeMostrarError(control) ? mensajeDeControl(control) : '';
  });
}
