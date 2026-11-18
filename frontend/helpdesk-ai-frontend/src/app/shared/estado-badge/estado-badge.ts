import { Component, input } from '@angular/core';
import { EstadoTicket } from '../../core/models/ticket.model';

/** Etiqueta de color según el estado del ticket (espejo del enum EstadoTicket de Java). */
@Component({
  selector: 'app-estado-badge',
  styleUrl: './estado-badge.scss',
  template: `
    <span class="badge-estado badge-estado--{{ estado() }}">
      @switch (estado()) {
        @case ('NUEVO') { <i class="bi bi-circle"></i> Nuevo }
        @case ('EN_PROGRESO') { <i class="bi bi-arrow-repeat"></i> En progreso }
        @case ('RESUELTO') { <i class="bi bi-check-circle"></i> Resuelto }
        @default { <i class="bi bi-lock"></i> Cerrado }
      }
    </span>
  `,
})
export class EstadoBadge {
  readonly estado = input.required<EstadoTicket>();
}
