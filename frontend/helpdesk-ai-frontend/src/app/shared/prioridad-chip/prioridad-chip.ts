import { Component, computed, input } from '@angular/core';
import { PrioridadTicket } from '../../core/models/ticket.model';

const ETIQUETAS: Record<PrioridadTicket, string> = { BAJA: 'Baja', MEDIA: 'Media', ALTA: 'Alta', CRITICA: 'Crítica' };

/** Chip de prioridad. El padre decide si muestra el ícono: [icono]="true". */
@Component({
  selector: 'app-prioridad-chip',
  styleUrl: './prioridad-chip.scss',
  template: `
    <span class="chip chip--{{ prioridad() }}">
      @if (icono()) {
        <i class="bi" [class.bi-exclamation-octagon-fill]="urgente()" [class.bi-flag]="!urgente()"></i>
      }
      {{ etiqueta() }}
    </span>
  `,
})
export class PrioridadChip {
  readonly prioridad = input.required<PrioridadTicket>();
  readonly icono = input(false);

  protected readonly etiqueta = computed(() => ETIQUETAS[this.prioridad()]);
  protected readonly urgente = computed(() => this.prioridad() === 'CRITICA' || this.prioridad() === 'ALTA');
}
