import { Component, OnInit, inject, signal, computed } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Ticket, TicketService } from '../../../core/services/ticket';

@Component({
  imports: [CommonModule, FormsModule, RouterLink],
  selector: 'app-bandeja',
  styleUrl: './bandeja.scss',
  templateUrl: './bandeja.html',
})
export class Bandeja implements OnInit {
  private ticketService = inject(TicketService);

  tickets = signal<Ticket[]>([]);
  cargando = signal(true);

  filtroEstado = signal('');
  filtroPrioridad = signal('');

  ticketsFiltrados = computed(() => {
    const estado = this.filtroEstado();
    const prioridad = this.filtroPrioridad();
    return this.tickets().filter((t) => {
      const pasaEstado = !estado || t.estado === estado;
      const pasaPrioridad = !prioridad || t.prioridad === prioridad;
      return pasaEstado && pasaPrioridad;
    });
  });

  totalAbiertos = computed(
    () => this.tickets().filter((t) => t.estado === 'NUEVO' || t.estado === 'EN_PROGRESO').length
  );
  totalUrgentes = computed(
    () =>
      this.tickets().filter(
        (t) => (t.prioridad === 'ALTA' || t.prioridad === 'CRITICA') && t.estado !== 'CERRADO'
      ).length
  );
  totalSinAsignar = computed(
    () => this.tickets().filter((t) => !t.tecnicoAsignado && t.estado !== 'CERRADO').length
  );
  totalResueltos = computed(
    () => this.tickets().filter((t) => t.estado === 'RESUELTO' || t.estado === 'CERRADO').length
  );
  totalVencidos = computed(() => this.tickets().filter((t) => t.vencido).length);

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.cargando.set(true);
    this.ticketService.listar().subscribe({
      next: (tickets) => {
        this.tickets.set(tickets);
        this.cargando.set(false);
      },
      error: () => this.cargando.set(false),
    });
  }
}
