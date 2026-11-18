import { Component, computed, input, output } from '@angular/core';

type TipoAlerta = 'success' | 'danger' | 'warning' | 'info';

const ICONOS: Record<TipoAlerta, string> = {
  success: 'bi-check-circle-fill',
  danger: 'bi-exclamation-triangle-fill',
  warning: 'bi-exclamation-circle-fill',
  info: 'bi-info-circle-fill',
};

/**
 * Mensaje de éxito o error. El texto lo pone el padre (ng-content) y, si escucha (cerrar),
 * aparece la "x" para descartarlo:
 *   <app-alerta tipo="success" (cerrar)="exito.set('')">{{ exito() }}</app-alerta>
 */
@Component({
  selector: 'app-alerta',
  template: `
    <div class="alert alert-{{ tipo() }} d-flex align-items-start gap-2 py-2" [attr.role]="tipo() === 'danger' ? 'alert' : 'status'">
      <i class="bi {{ icono() }} mt-1"></i>
      <div class="flex-grow-1"><ng-content /></div>
      @if (cerrable()) {
        <button type="button" class="btn-close" aria-label="Cerrar" (click)="cerrar.emit()"></button>
      }
    </div>
  `,
})
export class Alerta {
  readonly tipo = input<TipoAlerta>('danger');
  readonly cerrable = input(true);
  readonly cerrar = output<void>();

  protected readonly icono = computed(() => ICONOS[this.tipo()]);
}
