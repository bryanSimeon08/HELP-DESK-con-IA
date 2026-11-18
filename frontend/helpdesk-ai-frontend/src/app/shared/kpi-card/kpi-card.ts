import { DecimalPipe } from '@angular/common';
import { Component, computed, input } from '@angular/core';

export type ColorKpi = 'primary' | 'success' | 'warning' | 'danger' | 'secondary' | 'info';

/** Tarjeta de indicador (bandeja, dashboard, equipo). */
@Component({
  selector: 'app-kpi-card',
  imports: [DecimalPipe],
  styleUrl: './kpi-card.scss',
  template: `
    <div class="kpi" [class.kpi--destacado]="destacado()">
      <div class="kpi__icono bg-{{ color() }}-subtle text-{{ color() }}"><i class="bi {{ icono() }}"></i></div>
      <div>
        <div class="kpi__valor">
          @if (esNumero()) { {{ valor() | number: '1.0-1' }} } @else { {{ valor() }} }
        </div>
        <div class="kpi__etiqueta">{{ etiqueta() }}</div>
      </div>
    </div>
  `,
})
export class KpiCard {
  readonly etiqueta = input.required<string>();
  readonly valor = input.required<number | string>();
  readonly icono = input('bi-bar-chart');
  readonly color = input<ColorKpi>('primary');
  /** Indicador de alerta (vencidos, sin asignar...): se resalta si su valor es mayor que cero. */
  readonly alerta = input(false);

  protected readonly esNumero = computed(() => typeof this.valor() === 'number');
  protected readonly destacado = computed(() => this.alerta() && Number(this.valor()) > 0);
}
