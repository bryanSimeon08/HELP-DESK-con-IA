import { Component, computed, input } from '@angular/core';
import { Conteo } from '../../../core/models/usuario.model';

/** Gráfico de barras horizontales hecho con HTML y CSS (sin librerías). */
@Component({
  selector: 'app-barras',
  styleUrl: './barras.scss',
  template: `
    @for (c of datos(); track c.etiqueta) {
      <div class="barra">
        <span class="barra__etiqueta" [title]="c.etiqueta">{{ c.etiqueta }}</span>
        <div class="barra__pista">
          <div class="barra__relleno" [style.width.%]="(c.cantidad / maximo()) * 100"
               [style.background]="colores()[c.etiqueta] ?? color()"></div>
        </div>
        <span class="barra__valor">{{ c.cantidad }}</span>
      </div>
    } @empty {
      <p class="text-muted small mb-0">{{ vacio() }}</p>
    }
  `,
})
export class Barras {
  readonly datos = input.required<Conteo[]>();
  readonly color = input('#1b6fc4');
  /** Color propio por etiqueta (p. ej. uno por estado); si no hay, se usa "color". */
  readonly colores = input<Record<string, string>>({});
  readonly vacio = input('Sin datos todavía.');

  protected readonly maximo = computed(() => Math.max(1, ...this.datos().map((c) => c.cantidad)));
}
