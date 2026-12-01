import { httpResource } from '@angular/common/http';
import { Component, computed, inject, signal, viewChild } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { EstadoTicket, PrioridadTicket, Ticket } from '../../../core/models/ticket.model';
import { TicketService } from '../../../core/services/ticket.service';
import { mensajeError } from '../../../core/utils/mensaje-error';
import { Buscador } from '../../../shared/buscador/buscador';
import { EstadoBadge } from '../../../shared/estado-badge/estado-badge';
import { KpiCard } from '../../../shared/kpi-card/kpi-card';
import { Panel } from '../../../shared/panel/panel';
import { PrioridadChip } from '../../../shared/prioridad-chip/prioridad-chip';

/**
 * Bandeja del personal. Usa httpResource (laboratorio 14): la petición se repite sola cuando
 * cambia un filtro (son signals) y la vista cubre los 4 estados: cargando, error, vacío y datos.
 */
@Component({
  selector: 'app-bandeja',
  imports: [ReactiveFormsModule, RouterLink, Buscador, KpiCard, Panel, EstadoBadge, PrioridadChip],
  templateUrl: './bandeja.html',
  styleUrl: './bandeja.scss',
})
export class Bandeja {
  private readonly ticketsApi = inject(TicketService);
  private readonly router = inject(Router);
  private readonly fb = inject(NonNullableFormBuilder);

  protected readonly filtros = this.fb.group({
    estado: this.fb.control<EstadoTicket | ''>(''),
    prioridad: this.fb.control<PrioridadTicket | ''>(''),
  });
  private readonly valoresFiltros = toSignal(this.filtros.valueChanges, { initialValue: this.filtros.getRawValue() });
  protected readonly texto = signal('');

  // viewChild: la bandeja le pide al buscador que se limpie (botón "Limpiar filtros").
  private readonly buscador = viewChild.required(Buscador);

  /** Resultado de /tickets/buscar: se vuelve a pedir cuando cambia un filtro o el texto. */
  protected readonly resultado = httpResource<Ticket[]>(() => {
    const { url, params } = this.ticketsApi.peticionBusqueda({ ...this.valoresFiltros(), texto: this.texto() });
    return { url, params };
  });

  /** Todos los tickets, para los indicadores de arriba (no dependen de los filtros). */
  private readonly todos = httpResource<Ticket[]>(() => this.ticketsApi.url);

  protected readonly hayFiltros = computed(() => {
    const { estado, prioridad } = this.valoresFiltros();
    return !!estado || !!prioridad || !!this.texto();
  });

  protected readonly errorResultado = computed(() =>
    this.resultado.error() ? mensajeError(this.resultado.error(), 'No se pudieron cargar los tickets.') : '',
  );

  protected readonly kpis = computed(() => {
    // Mientras carga o si falló (API apagada, sin red): "—", nunca un 0 que parezca un dato real.
    if (!this.todos.hasValue()) {
      return { abiertos: '—', urgentes: '—', vencidos: '—', sinAsignar: '—', resueltos: '—' };
    }
    const tickets = this.todos.value();
    // Pendiente de trabajo = nuevo o en progreso. Uno RESUELTO ya no es urgente ni espera técnico.
    const abierto = (t: Ticket) => t.estado === 'NUEVO' || t.estado === 'EN_PROGRESO';
    return {
      abiertos: tickets.filter(abierto).length,
      urgentes: tickets.filter((t) => (t.prioridad === 'ALTA' || t.prioridad === 'CRITICA') && abierto(t)).length,
      vencidos: tickets.filter((t) => t.vencido).length,
      sinAsignar: tickets.filter((t) => !t.tecnicoAsignado && abierto(t)).length,
      resueltos: tickets.filter((t) => t.estado === 'RESUELTO' || t.estado === 'CERRADO').length,
    };
  });

  refrescar(): void {
    this.resultado.reload();
    this.todos.reload();
  }

  limpiarFiltros(): void {
    this.filtros.reset();
    this.buscador().limpiar();
  }

  abrir(ticket: Ticket): void {
    this.router.navigate(['/tickets', ticket.id]);
  }
}
