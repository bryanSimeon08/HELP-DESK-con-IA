import { DecimalPipe } from '@angular/common';
import { Component, computed, input, output } from '@angular/core';
import { AnalisisIa } from '../../../core/models/ticket.model';
import { Panel } from '../../../shared/panel/panel';

/**
 * Sugerencia de la IA para el ticket. Solo muestra: las acciones (aceptar, corregir, analizar)
 * las avisa al padre con output(), que es quien llama a la API.
 */
@Component({
  selector: 'app-panel-ia',
  imports: [Panel, DecimalPipe],
  styleUrl: './panel-ia.scss',
  template: `
    <app-panel titulo="Sugerencia de la IA" icono="bi-stars" acento="ia">
      @if (cargando()) {
        <p class="text-muted small mb-0" role="status">
          <span class="spinner-border spinner-border-sm me-2"></span>Analizando ticket...
        </p>
      } @else if (analisis(); as a) {
        <div class="row row-cols-2 g-2 mb-3">
          <div class="col">
            <div class="dato"><span class="dato__etiqueta">Categoría</span>{{ a.categoriaSugerida || '—' }}</div>
          </div>
          <div class="col">
            <div class="dato"><span class="dato__etiqueta">Prioridad</span>{{ a.prioridadSugerida || '—' }}</div>
          </div>
        </div>

        <p class="small text-muted mb-2">{{ a.resumen }}</p>

        <div class="d-flex align-items-center gap-2 mb-3">
          <div class="progress flex-grow-1 confianza" role="progressbar" [attr.aria-valuenow]="confianza()"
               aria-valuemin="0" aria-valuemax="100" aria-label="Confianza de la IA">
            <div class="progress-bar bg-primary" [style.width.%]="confianza()"></div>
          </div>
          <span class="small text-muted">{{ confianza() | number: '1.0-0' }}% confianza</span>
        </div>

        @if (a.feedbackTecnico === 'PENDIENTE') {
          <div class="d-flex gap-2">
            <button class="btn btn-sm btn-outline-success flex-fill" type="button" (click)="feedback.emit('ACEPTADO')">
              <i class="bi bi-hand-thumbs-up me-1"></i>Aceptar
            </button>
            <button class="btn btn-sm btn-outline-secondary flex-fill" type="button" (click)="feedback.emit('CORREGIDO')">
              <i class="bi bi-pencil me-1"></i>Corregir
            </button>
          </div>
        } @else {
          <span class="badge" [class.bg-success]="a.feedbackTecnico === 'ACEPTADO'" [class.bg-secondary]="a.feedbackTecnico !== 'ACEPTADO'">
            <i class="bi bi-check2 me-1"></i>
            {{ a.feedbackTecnico === 'ACEPTADO' ? 'Sugerencia aceptada' : 'Marcada como corregida' }}
          </span>
        }
      } @else {
        <p class="small text-muted mb-2">
          El análisis de IA aún no está disponible para este ticket (puede seguir en proceso o haber fallado).
        </p>
        <button class="btn btn-sm btn-outline-primary" type="button" (click)="reanalizar.emit()">
          <i class="bi bi-arrow-clockwise me-1"></i>Analizar ahora
        </button>
      }
    </app-panel>
  `,
})
export class PanelIa {
  readonly analisis = input<AnalisisIa | null>(null);
  readonly cargando = input(false);

  readonly feedback = output<'ACEPTADO' | 'CORREGIDO'>();
  readonly reanalizar = output<void>();

  protected readonly confianza = computed(() => (this.analisis()?.confianza ?? 0) * 100);
}
